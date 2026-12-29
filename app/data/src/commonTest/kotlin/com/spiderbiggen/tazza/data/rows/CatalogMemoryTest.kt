package com.spiderbiggen.tazza.data.rows

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.ShopImportId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private const val TIMES =
    """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""

/** An app in a browser, which has no store. */
class CatalogMemoryTest {
    private val responses = mutableMapOf<String, String>()
    private val failing = mutableMapOf<String, HttpStatusCode>()
    private val requests = mutableListOf<String>()
    private val editTimes = mutableListOf<String?>()

    private val koin =
        testKoin(
            MockEngine { request ->
                val path = request.url.encodedPath
                requests += "${request.method.value} $path"
                editTimes += request.headers["Edited-At"]
                val body =
                    when (request.method) {
                        HttpMethod.Get -> responses[path]
                        HttpMethod.Put -> roaster(path.substringAfterLast('/'))
                        else -> "[]"
                    }
                respond(
                    body ?: "[]",
                    failing[path] ?: HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        )
    private val refresher = koin.get<Refresher>()
    private val roasters = koin.get<RoasterRepository>()

    private fun roaster(id: String) =
        """{"id":"$id","name":"Roaster $id","created_by":"u1",$TIMES}"""

    private suspend fun ids() = roasters.roasters().first().map { list -> list.map { it.id.value } }

    @Test
    fun `given nothing loaded when refreshed then it is remembered`() = runTest {
        assertEquals(Stored(emptyList(), isComplete = false), ids())
        responses["/api/v1/roasters"] = "[${roaster("r1")}]"

        assertEquals(emptyMap(), refresher.refresh(setOf(DataPart.Roasters)))

        assertEquals(Stored(listOf("r1"), isComplete = true), ids())
    }

    @Test
    fun `given a loaded list when a refresh fails then it stays`() = runTest {
        responses["/api/v1/roasters"] = "[${roaster("r1")}]"
        refresher.refresh(setOf(DataPart.Roasters))
        failing["/api/v1/roasters"] = HttpStatusCode.InternalServerError

        val failures = refresher.refresh(setOf(DataPart.Roasters, DataPart.Beans))

        assertEquals(setOf(DataPart.Roasters), failures.keys)
        assertEquals(Stored(listOf("r1"), isComplete = true), ids())
    }

    @Test
    fun `given an edit or an import when it succeeds then the list is loaded again`() = runTest {
        responses["/api/v1/roasters"] = "[${roaster("r1")}]"

        roasters.saveRoaster(Roaster(RoasterId("r1"), "Roaster r1", null, null))
        assertEquals(listOf("r1"), ids().value)

        responses["/api/v1/roasters"] = "[${roaster("r1")},${roaster("r2")}]"
        koin.get<ShopImportRepository>().addBeans(ShopImportId("i1"), "x", setOf(BeanId("b1")))
        assertEquals(listOf("r1", "r2"), ids().value)

        responses["/api/v1/roasters"] = "[]"
        roasters.deleteRoaster(RoasterId("r1"))
        assertEquals(Stored(emptyList(), isComplete = true), ids())
        assertEquals(setOf<String?>(null), editTimes.toSet(), "only an edit that waited has a time")
    }

    @Test
    fun `given loaded lists when logged out then nothing is left`() = runTest {
        responses["/api/v1/roasters"] = "[${roaster("r1")}]"
        refresher.refresh(setOf(DataPart.Roasters, DataPart.Beans))

        koin.get<AuthRepository>().logout()

        assertEquals(Stored(emptyList(), isComplete = false), ids())
        assertEquals(
            Stored(emptyList(), isComplete = false),
            koin.get<BeanRepository>().beans().first(),
        )
    }

    @Test
    fun `given one roaster when refreshed then it is replaced or removed`() = runTest {
        responses["/api/v1/roasters"] = "[${roaster("r1")},${roaster("r2")}]"
        refresher.refresh(setOf(DataPart.Roasters))
        responses["/api/v1/roasters/r1"] =
            """{"id":"r1","name":"Renamed","created_by":"u1",$TIMES}"""
        failing["/api/v1/roasters/r2"] = HttpStatusCode.NotFound

        assertEquals(Unit.right(), refresher.refreshRoaster(RoasterId("r1")))
        assertEquals(
            DomainError.NotFound.left(),
            refresher.refreshRoaster(RoasterId("r2")),
        )

        assertEquals(listOf("Renamed"), roasters.roasters().first().value.map { it.name })
    }

    @Test
    fun `given a bean the server no longer has when refreshed then it is removed`() = runTest {
        val beans = koin.get<BeanRepository>()
        responses["/api/v1/beans"] =
            """[{"id":"b1","name":"Gesha","is_blend":false,"created_by":"u1",$TIMES}]"""
        refresher.refresh(setOf(DataPart.Beans))
        failing["/api/v1/beans/b1"] = HttpStatusCode.NotFound

        assertEquals(DomainError.NotFound.left(), refresher.refreshBean(BeanId("b1")))

        assertEquals(Stored(emptyList(), isComplete = true), beans.beans().first())
    }

    @Test
    fun `given what is the user's own when used then there is nothing and no request`() = runTest {
        val own = DataPart.entries.filter { it.isPersonal } + DataPart.Methods + DataPart.Recipes

        assertEquals(emptyMap(), refresher.refresh(own.toSet()))

        val bags = koin.get<BagRepository>()
        val grinders = koin.get<GrinderRepository>()
        val flows =
            listOf(
                bags.bags(),
                koin.get<BrewRepository>().brews(),
                grinders.ownGrinders(),
                koin.get<BrewerRepository>().ownBrewers(),
                koin.get<MethodRepository>().methods(),
                koin.get<RecipeRepository>().recipes(),
            )
        flows.forEach { assertEquals(Stored(emptyList(), isComplete = false), it.first()) }
        assertEquals(Stored(emptyMap(), isComplete = false), grinders.references().first())
        val bag = Bag(BagId("p1"), BeanId("b1"))
        assertIs<DomainError.Unexpected>(bags.saveBag(bag).leftOrNull())
        assertIs<DomainError.Unexpected>(bags.deleteBag(bag.id).leftOrNull())
        assertEquals(emptyList(), requests)
    }

    @Test
    fun `given two requests when the older one answers last then the newer answer stays`() =
        runTest {
            val slow = CompletableDeferred<Int>()
            val answers = ArrayDeque(listOf(slow, CompletableDeferred(2)))
            val remembered = Remembered(0) { answers.removeFirst().await().right() }
            val older = async { remembered.refresh() }
            testScheduler.runCurrent()

            remembered.refresh()
            slow.complete(1)
            older.await()

            assertEquals(Stored(2, isComplete = true), remembered.stored.first())
        }

    @Test
    fun `given a request on its way when cleared then its answer is ignored`() = runTest {
        val slow = CompletableDeferred<Int>()
        val remembered = Remembered(0) { slow.await().right() }
        val refreshing = async { remembered.refresh() }
        testScheduler.runCurrent()

        remembered.clear()
        slow.complete(1)
        refreshing.await()

        assertEquals(Stored(0, isComplete = false), remembered.stored.first())
    }
}

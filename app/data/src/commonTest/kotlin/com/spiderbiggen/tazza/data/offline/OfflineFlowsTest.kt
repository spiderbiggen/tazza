package com.spiderbiggen.tazza.data.offline

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** What the repositories give from the device, apart from what the server does. */
class OfflineFlowsTest {
    private val server = FakeServer()
    private val koin = server.koin
    private val refresher = koin.get<Refresher>()
    private val bags = koin.get<BagRepository>()
    private val beans = koin.get<BeanRepository>()
    private val roasters = koin.get<RoasterRepository>()

    private val nothing = Stored(emptyList<String>(), isComplete = false)

    private suspend fun bagIds() = bags.bags().first().map { list -> list.map { it.id.value } }

    private suspend fun beanIds() = beans.beans().first().map { list -> list.map { it.id.value } }

    private suspend fun roasterNames() =
        roasters.roasters().first().map { list -> list.map { it.name } }

    private fun bag(id: String) = """{"id":"$id","bean_id":"b1",$TIMES}"""

    private fun bean(id: String) =
        """{"id":"$id","name":"Bean $id","is_blend":false,"created_by":"u1",$TIMES}"""

    private fun roaster(id: String) =
        """{"id":"$id","name":"Roaster $id","created_by":"u1",$TIMES}"""

    private suspend fun synced() {
        server.login()
        server.changes = mapOf("bags" to "[${bag("p1")}]", "beans" to "[${bean("b1")}]")
        assertEquals(emptyMap(), refresher.refresh(setOf(DataPart.Bags)))
        server.changes = emptyMap()
        server.later()
    }

    @Test
    fun `given a device that never synced when read then nothing is there and not complete`() =
        runTest {
            server.login()

            assertEquals(nothing, bagIds())
            assertEquals(nothing, beanIds())
            assertEquals(emptyList(), server.sent)
        }

    @Test
    fun `given no bags on the server when synced then that is complete`() = runTest {
        server.login()

        refresher.refresh(setOf(DataPart.Bags))

        assertEquals(Stored(emptyList(), isComplete = true), bagIds())
    }

    @Test
    fun `given a synced device when a request hangs then the stored rows are there`() = runTest {
        synced()
        val hold = Hold()
        server.held["/api/v1/sync"] = hold
        server.changes = mapOf("bags" to "[${bag("p2")}]")
        val refreshing = async { refresher.refresh(setOf(DataPart.Bags)) }

        assertEquals(Stored(listOf("p1"), isComplete = true), bagIds())

        hold.release()
        assertEquals(emptyMap(), refreshing.await())
        assertEquals(setOf("p1", "p2"), bagIds().value.toSet())
    }

    @Test
    fun `given the server is down when refreshed then that is returned and the rows stay`() =
        runTest {
            synced()
            server.isDown = true

            val failures = refresher.refresh(setOf(DataPart.Bags, DataPart.Beans))

            assertEquals(setOf(DataPart.Bags, DataPart.Beans), failures.keys)
            assertTrue(failures.values.all { it is DomainError.Unavailable })
            assertEquals(Stored(listOf("p1"), isComplete = true), bagIds())
        }

    @Test
    fun `given a rejected login when refreshed then that is returned and the rows stay`() =
        runTest {
            synced()
            server.syncStatus = HttpStatusCode.Unauthorized

            assertEquals(
                mapOf(DataPart.Brews to DomainError.Unauthorized),
                refresher.refresh(setOf(DataPart.Brews)),
            )
            assertEquals(Stored(listOf("p1"), isComplete = true), bagIds())
        }

    @Test
    fun `given beans from a sync when read then they are not the whole catalog`() = runTest {
        synced()
        assertEquals(Stored(listOf("b1"), isComplete = false), beanIds())
        server.responses["/api/v1/beans"] = "[${bean("b1")},${bean("b2")}]"

        refresher.refresh(setOf(DataPart.Beans))

        assertEquals(Stored(listOf("b1", "b2"), isComplete = true), beanIds())
    }

    @Test
    fun `given rows of one user when another logs in then they are never given`() = runTest {
        synced()
        // The server has not told yet who this is.
        server.login("t2")
        assertEquals(nothing, bagIds())

        server.userId = "u2"
        server.changes = mapOf("bags" to "[${bag("p9")}]")
        refresher.refresh(setOf(DataPart.Bags))

        assertEquals(Stored(listOf("p9"), isComplete = true), bagIds())
    }

    @Test
    fun `given the same user when logged in again then the rows come back`() = runTest {
        synced()
        server.login("t2")

        refresher.refresh(setOf(DataPart.Bags))

        assertEquals(Stored(listOf("p1"), isComplete = true), bagIds())
    }

    @Test
    fun `given a logout then nothing is left`() = runTest {
        synced()

        koin.get<AuthRepository>().logout()

        assertEquals(nothing, bagIds())
        assertEquals(nothing, beanIds())
    }

    @Test
    fun `given an edit when it is made then the flow has it without a refresh`() = runTest {
        synced()
        server.isDown = true

        assertEquals(Unit.right(), bags.saveBag(Bag(BagId("p2"), BeanId("b1"))))

        assertEquals(setOf("p1", "p2"), bagIds().value.toSet())
    }

    @Test
    fun `given a list that was made before an edit when it arrives then it is loaded again`() =
        runTest {
            server.login()
            server.responses["/api/v1/roasters"] = "[${roaster("r1")}]"
            val hold = Hold()
            server.held["/api/v1/roasters"] = hold
            val refreshing = async { refresher.refresh(setOf(DataPart.Roasters)) }
            hold.reached.await()

            roasters.saveRoaster(Roaster(RoasterId("r2"), "New", null, null))
            assertEquals(listOf("New"), roasterNames().value)
            server.responses["/api/v1/roasters"] =
                """[${roaster("r1")},{"id":"r2","name":"New","created_by":"u1",$TIMES}]"""
            hold.release()

            assertEquals(emptyMap(), refreshing.await())
            assertEquals(Stored(listOf("New", "Roaster r1"), isComplete = true), roasterNames())
            assertEquals(2, server.sent.count { it.toString() == "GET /api/v1/roasters" })
        }

    @Test
    fun `given a stored bean when the server no longer has it then it is removed`() = runTest {
        synced()
        server.missing += "/api/v1/beans/b1"

        assertEquals(DomainError.NotFound.left(), refresher.refreshBean(BeanId("b1")))

        assertEquals(emptyList(), beanIds().value)
    }

    @Test
    fun `given one bean or roaster when refreshed then it is stored or the failure returned`() =
        runTest {
            server.login()
            server.responses["/api/v1/beans/b2"] = bean("b2")
            server.responses["/api/v1/roasters/r1"] = roaster("r1")

            assertEquals(Unit.right(), refresher.refreshBean(BeanId("b2")))
            assertEquals(Unit.right(), refresher.refreshRoaster(RoasterId("r1")))
            assertEquals(Stored(listOf("b2"), isComplete = false), beanIds())
            assertEquals(Stored(listOf("Roaster r1"), isComplete = false), roasterNames())

            server.isDown = true
            server.later()
            assertIs<DomainError.Unavailable>(refresher.refreshBean(BeanId("b2")).leftOrNull())
            assertEquals(listOf("b2"), beanIds().value)
        }

    @Test
    fun `given rows of another version of the app when read then they are fetched again`() =
        runTest {
            synced()
            server.store.transaction { putRow("bag", "p1", """{"from":"another version"}""") }
            server.changes = mapOf("bags" to "[${bag("p1")},${bag("p2")}]")

            val seen = mutableListOf<Stored<List<Bag>>>()
            val last =
                bags.bags().first { stored ->
                    seen += stored
                    stored.isComplete
                }

            assertEquals(setOf("p1", "p2"), last.value.map { it.id.value }.toSet())
            // Until then nobody is told that there are no bags.
            assertTrue(seen.dropLast(1).none { it.isComplete })
            assertEquals(null, server.cursors.last())
        }

    @Test
    fun `given each part when refreshed then its flow is complete`() = runTest {
        server.login()
        server.responses["/api/v1/methods"] = """[{"id":"m1","name":"V60","category":"filter"}]"""
        server.changes =
            mapOf(
                "methods" to """[{"id":"m2","name":"Mine","category":"other"}]""",
                "user_grinders" to """[{"id":"g1","grinder_id":"n1",$TIMES}]""",
                "grind_references" to
                    """[{"user_grinder_id":"g1","references":[{"method_id":"m1",
                        "grind":{"main":12.0},"set_at":"2026-12-01T08:00:00Z"}]}]""",
            )

        assertEquals(emptyMap(), refresher.refresh(DataPart.entries.toSet()))

        val grinders = koin.get<GrinderRepository>()
        val brewers = koin.get<BrewerRepository>()
        val methods = koin.get<MethodRepository>()
        assertEquals(listOf("V60", "Mine"), methods.methods().first().value.map { it.name })
        assertEquals(listOf("Mine"), methods.ownMethods().first().value.map { it.name })
        assertEquals(1, grinders.references().first().value.values.single().size)
        assertEquals(1, server.cursors.size)
        val flows =
            listOf(
                bags.bags(),
                koin.get<BrewRepository>().brews(),
                grinders.models(),
                grinders.ownGrinders(),
                grinders.references(),
                brewers.models(),
                brewers.ownBrewers(),
                methods.methods(),
                koin.get<RecipeRepository>().recipes(),
                beans.beans(),
                roasters.roasters(),
                koin.get<FlavorTagRepository>().flavorTags(),
                koin.get<OriginRepository>().origins(),
            )
        assertTrue(flows.all { it.first().isComplete })
    }
}

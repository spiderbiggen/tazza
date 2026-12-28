package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

/** Brewers, and deleting own gear. */
class GearRepositoriesTest {
    private val requests = mutableListOf<HttpRequestData>()

    /** Without the lists that are loaded again after an edit. */
    private val writes
        get() = requests.filter { it.method != HttpMethod.Get }

    private fun koin(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        testKoin(
            MockEngine { request ->
                requests += request
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        )

    private fun brewers(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        koin(body, status).get<BrewerRepository>()

    private val times =
        """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""
    private val full = UserBrewer(UserBrewerId("b1"), BrewerModelId("m1"), "Kitchen", "54 mm")
    private val minimal = UserBrewer(UserBrewerId("b2"), BrewerModelId("m1"))

    @Test
    fun `given brewer models when listed then every kind is mapped`() = runTest {
        val body =
            """
            [{"id":"1","brand":"Sage","name":"Bambino","aliases":["Breville Bambino"],
              "category":"espresso","temp_control":"none","notes":"54 mm"},
             {"id":"2","brand":"Gaggia","name":"Classic","category":"immersion","temp_control":"fixed"},
             {"id":"3","brand":"Hario","name":"V60","category":"filter","temp_control":"adjustable"}]
            """

        val models =
            koin(body).load(DataPart.BrewerModels) { get<BrewerRepository>().models() }.getOrNull()

        assertEquals(
            listOf(
                BrewerModel(
                    BrewerModelId("1"),
                    "Sage",
                    "Bambino",
                    MethodCategory.Espresso,
                    TempControl.None,
                    listOf("Breville Bambino"),
                    "54 mm",
                ),
                BrewerModel(
                    BrewerModelId("2"),
                    "Gaggia",
                    "Classic",
                    MethodCategory.Immersion,
                    TempControl.Fixed,
                ),
                BrewerModel(
                    BrewerModelId("3"),
                    "Hario",
                    "V60",
                    MethodCategory.Filter,
                    TempControl.Adjustable,
                ),
            ),
            models,
        )
        assertEquals("/api/v1/brewers", requests.single().url.encodedPath)
    }

    @Test
    fun `given own brewers when listed then optional fields may be missing`() = runTest {
        val body =
            """
            [{"id":"b1","brewer_id":"m1","nickname":"Kitchen","notes":"54 mm",$times},
             {"id":"b2","brewer_id":"m1",$times}]
            """

        assertEquals(
            listOf(full, minimal).right(),
            koin(body).load(DataPart.OwnBrewers) { get<BrewerRepository>().ownBrewers() },
        )
        assertEquals("/api/v1/me/brewers", requests.single().url.encodedPath)
    }

    @Test
    fun `given a full and a minimal brewer when saved then its fields are put under its id`() =
        runTest {
            val expected =
                mapOf(
                    full to """{"brewer_id":"m1","nickname":"Kitchen","notes":"54 mm"}""",
                    minimal to """{"brewer_id":"m1"}""",
                )
            expected.forEach { (brewer, fields) ->
                val response = """{"id":"b1","brewer_id":"m1",$times}"""
                val saved = brewers(response, HttpStatusCode.Created).saveBrewer(brewer)
                assertEquals(Unit.right(), saved)

                val request = writes.last()
                assertEquals(HttpMethod.Put, request.method)
                assertEquals("/api/v1/me/brewers/${brewer.id.value}", request.url.encodedPath)
                val sent = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
                assertEquals(
                    Json.parseToJsonElement(fields).jsonObject.toMap(),
                    sent.jsonObject.filterValues { it != JsonNull },
                )
            }
        }

    @Test
    fun `given own gear when deleted then the requests name it`() = runTest {
        val koin = koin("", HttpStatusCode.NoContent)

        val brewer = koin.get<BrewerRepository>().deleteBrewer(full.id)
        val grinder = koin.get<GrinderRepository>().deleteGrinder(UserGrinderId("g1"))

        assertEquals(listOf(Unit.right(), Unit.right()), listOf(brewer, grinder))
        assertEquals(
            listOf("/api/v1/me/brewers/b1", "/api/v1/me/grinders/g1"),
            writes.map { it.url.encodedPath },
        )
        assertEquals(setOf(HttpMethod.Delete), writes.map { it.method }.toSet())
    }

    @Test
    fun `given gear that is gone when deleted then that is returned`() = runTest {
        val koin = koin("""{"error":"no"}""", HttpStatusCode.NotFound)

        val brewer = koin.get<BrewerRepository>().deleteBrewer(full.id)
        val grinder = koin.get<GrinderRepository>().deleteGrinder(UserGrinderId("g1"))

        assertEquals(DomainError.NotFound.left(), brewer)
        assertEquals(DomainError.NotFound.left(), grinder)
    }
}

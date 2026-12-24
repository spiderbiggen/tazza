package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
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
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.koin.core.Koin

/** Storing beans, roasters and own grinders. */
class SaveRepositoriesTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val times =
        """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""

    private fun koin(body: String, status: HttpStatusCode = HttpStatusCode.Created): Koin =
        testKoin(
            MockEngine { request ->
                requests += request
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        )

    private val beanResponse =
        """{"id":"b1","name":"Gesha","is_blend":false,"created_by":"u",$times}"""
    private val roasterResponse = """{"id":"r1","name":"Nordlys","created_by":"u",$times}"""
    private val grinderResponse = """{"id":"g1","grinder_id":"m1",$times}"""

    private val minimalBean =
        Bean(
            id = BeanId("b1"),
            roasterId = null,
            name = "Gesha",
            originCountry = null,
            process = null,
            variety = null,
            roastLevel = null,
            flavorNotes = emptyList(),
            flavorTags = emptyList(),
            isBlend = false,
            barcode = null,
        )
    private val minimalRoaster = Roaster(RoasterId("r1"), "Nordlys", null, null)
    private val minimalGrinder =
        UserGrinder(UserGrinderId("g1"), GrinderModelId("m1"), null, null, null)

    /** The body of the only request, which must be a PUT to [path]. Null means not set. */
    private suspend fun sentTo(path: String): JsonObject {
        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals(path, request.url.encodedPath)
        val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
        return JsonObject(body.jsonObject.filterValues { it != JsonNull })
    }

    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject

    @Test
    fun `given a full bean when saved then every field is sent`() = runTest {
        val bean =
            minimalBean.copy(
                roasterId = RoasterId("r1"),
                originCountry = "Panama",
                process = "Washed",
                variety = "Gesha",
                roastLevel = RoastLevel.MediumLight,
                flavorNotes = listOf("jasmine", "peach"),
                flavorTags = listOf(FlavorTagId("floral")),
                isBlend = true,
                barcode = "871",
            )

        val result = koin(beanResponse).get<BeanRepository>().saveBean(bean)

        assertEquals(Either.Right(Unit), result)
        val expected =
            """
            {"name":"Gesha","roaster_id":"r1","origin_country":"Panama","process":"Washed",
             "variety":"Gesha","roast_level":"medium_light","flavor_notes":["jasmine","peach"],
             "flavor_tags":["floral"],"is_blend":true,"barcode":"871"}
            """
        assertEquals(json(expected), sentTo("/v1/beans/b1"))
    }

    @Test
    fun `given a bean with only a name when saved then nothing else is set`() = runTest {
        koin(beanResponse).get<BeanRepository>().saveBean(minimalBean)

        val expected = """{"name":"Gesha","flavor_notes":[],"flavor_tags":[],"is_blend":false}"""
        assertEquals(json(expected), sentTo("/v1/beans/b1"))
    }

    @Test
    fun `given a full roaster when saved then every field is sent`() = runTest {
        val roaster = minimalRoaster.copy(country = "Norway", website = "https://nordlys.test")

        koin(roasterResponse).get<RoasterRepository>().saveRoaster(roaster)

        val expected = """{"name":"Nordlys","country":"Norway","website":"https://nordlys.test"}"""
        assertEquals(json(expected), sentTo("/v1/roasters/r1"))
    }

    @Test
    fun `given a roaster with only a name when saved then nothing else is set`() = runTest {
        koin(roasterResponse).get<RoasterRepository>().saveRoaster(minimalRoaster)

        assertEquals(json("""{"name":"Nordlys"}"""), sentTo("/v1/roasters/r1"))
    }

    @Test
    fun `given a full grinder when saved then every field is sent`() = runTest {
        val grinder =
            minimalGrinder.copy(
                nickname = "Kitchen",
                calibratedAt = Instant.parse("2026-12-02T08:00:00Z"),
                notes = "Burr at 6",
            )

        koin(grinderResponse).get<GrinderRepository>().saveGrinder(grinder)

        val expected =
            """
            {"grinder_id":"m1","nickname":"Kitchen","calibrated_at":"2026-12-02T08:00:00Z",
             "notes":"Burr at 6"}
            """
        assertEquals(json(expected), sentTo("/v1/me/grinders/g1"))
    }

    @Test
    fun `given a grinder with only a model when saved then nothing else is set`() = runTest {
        koin(grinderResponse).get<GrinderRepository>().saveGrinder(minimalGrinder)

        assertEquals(json("""{"grinder_id":"m1"}"""), sentTo("/v1/me/grinders/g1"))
    }

    private suspend fun saveEach(koin: Koin): List<DomainError?> =
        listOf(
                koin.get<BeanRepository>().saveBean(minimalBean),
                koin.get<RoasterRepository>().saveRoaster(minimalRoaster),
                koin.get<GrinderRepository>().saveGrinder(minimalGrinder),
            )
            .map { it.leftOrNull() }

    @Test
    fun `given each status when saved then the matching error is returned`() = runTest {
        val expected =
            mapOf(
                HttpStatusCode.Unauthorized to DomainError.Unauthorized,
                HttpStatusCode.Forbidden to DomainError.Forbidden,
                HttpStatusCode.UnprocessableEntity to DomainError.Invalid("HTTP 422"),
            )
        expected.forEach { (status, error) ->
            assertEquals(List(3) { error }, saveEach(koin("""{"error":"no"}""", status)))
        }
    }

    @Test
    fun `given an unreachable server when saved then Unavailable is returned`() = runTest {
        saveEach(testKoin(MockEngine { error("connection refused") })).forEach {
            assertIs<DomainError.Unavailable>(it)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `given a bean when saved then it is announced only after a success`() = runTest {
        var status = HttpStatusCode.InternalServerError
        val beans =
            testKoin(
                    MockEngine {
                        respond(
                            beanResponse,
                            status,
                            headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    }
                )
                .get<BeanRepository>()
        var announced = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            beans.saves.collect { announced++ }
        }

        beans.saveBean(minimalBean)
        assertEquals(0, announced)

        status = HttpStatusCode.OK
        beans.saveBean(minimalBean)
        assertEquals(1, announced)
    }
}

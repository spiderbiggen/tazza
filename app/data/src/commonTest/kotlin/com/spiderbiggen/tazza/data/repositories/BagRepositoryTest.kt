package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository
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
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

class BagRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun bags(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        testKoin(
                MockEngine { request ->
                    requests += request
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            )
            .get<BagRepository>()

    private val times =
        """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""
    private val fullFields =
        """
        "bean_id":"b1","roasted_on":"2026-12-01","purchased_on":"2026-12-03","weight_g":250.0,
        "price_cents":1450,"opened_on":"2026-12-10","finished_on":"2026-12-24","notes":"gift"
        """
            .trimIndent()
    private val minimal = Bag(BagId("p2"), BeanId("b1"))
    private val full =
        Bag(
            id = BagId("p1"),
            beanId = BeanId("b1"),
            roastedOn = LocalDate(2026, 12, 1),
            purchasedOn = LocalDate(2026, 12, 3),
            weightG = 250.0,
            priceCents = 1450,
            openedOn = LocalDate(2026, 12, 10),
            finishedOn = LocalDate(2026, 12, 24),
            notes = "gift",
        )

    @Test
    fun `given a full and a minimal bag when listed then both are mapped`() = runTest {
        val body = """[{"id":"p1",$fullFields,$times},{"id":"p2","bean_id":"b1",$times}]"""

        assertEquals(listOf(full, minimal).right(), bags(body).getBags())
        assertEquals("/api/v1/bags", requests.single().url.encodedPath)
        assertEquals(emptySet(), requests.single().url.parameters.names())
    }

    @Test
    fun `given a bean when listed then the bags are filtered by it`() = runTest {
        bags("[]").getBags(BeanId("b1"))

        assertEquals("b1", requests.single().url.parameters["bean_id"])
    }

    @Test
    fun `given a full and a minimal bag when saved then its fields are put under its id`() =
        runTest {
            val expected = mapOf(full to "{$fullFields}", minimal to """{"bean_id":"b1"}""")
            expected.forEach { (bag, fields) ->
                val response = """{"id":"p1","bean_id":"b1",$times}"""
                assertEquals(Unit.right(), bags(response, HttpStatusCode.Created).saveBag(bag))

                val request = requests.last()
                assertEquals(HttpMethod.Put, request.method)
                assertEquals("/api/v1/bags/${bag.id.value}", request.url.encodedPath)
                val sent = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
                assertEquals(
                    Json.parseToJsonElement(fields).jsonObject.toMap(),
                    sent.jsonObject.filterValues { it != JsonNull },
                )
            }
        }

    @Test
    fun `given a bag when deleted then the request names it`() = runTest {
        assertEquals(Unit.right(), bags("", HttpStatusCode.NoContent).deleteBag(full.id))

        assertEquals(HttpMethod.Delete, requests.single().method)
        assertEquals("/api/v1/bags/p1", requests.single().url.encodedPath)
    }

    @Test
    fun `given a bag that is gone when saved or deleted then that is returned`() = runTest {
        val bags = bags("""{"error":"no"}""", HttpStatusCode.NotFound)

        assertEquals(DomainError.NotFound.left(), bags.saveBag(full))
        assertEquals(DomainError.NotFound.left(), bags.deleteBag(full.id))
    }
}

package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

private class Repositories(
    val roasters: RoasterRepository,
    val beans: BeanRepository,
    val flavorTags: FlavorTagRepository,
)

class CatalogRepositoriesTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun repositories(
        handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData
    ): Repositories {
        val engine = MockEngine { request ->
            requests += request
            handler(request)
        }
        val koin = testKoin(engine)
        return Repositories(koin.get(), koin.get(), koin.get())
    }

    private fun MockRequestHandleScope.json(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun MockRequestHandleScope.status(status: HttpStatusCode) =
        respond(
            """{"error":"nope"}""",
            status,
            headersOf(HttpHeaders.ContentType, "application/json"),
        )

    private val beanJson =
        """
        {"id":"b1","roaster_id":"r1","name":"Gesha","origin_country":"Panama","process":"washed",
         "roast_level":"Medium-Light","flavor_notes":["jasmine"],"flavor_tags":["floral"],
         "is_blend":false,"created_by":"u","created_at":"2026-01-02T03:04:05Z",
         "updated_at":"2026-01-02T03:04:05Z"}
        """
            .trimIndent()

    @Test
    fun `given a bean when fetched then it is mapped to the domain`() = runTest {
        val repos = repositories { json(beanJson) }

        val bean = repos.beans.getBean(BeanId("b1")).getOrNull()

        assertEquals("Gesha", bean?.name)
        assertEquals(RoasterId("r1"), bean?.roasterId)
        assertEquals(RoastLevel.MediumLight, bean?.roastLevel)
        assertEquals(listOf(FlavorTagId("floral")), bean?.flavorTags)
        assertEquals("/api/v1/beans/b1", requests.single().url.encodedPath)
    }

    @Test
    fun `given an unknown roast level when fetched then the level is null`() = runTest {
        val repos = repositories { json(beanJson.replace("Medium-Light", "burnt")) }

        assertNull(repos.beans.getBean(BeanId("b1")).getOrNull()?.roastLevel)
    }

    @Test
    fun `given a roaster when fetched then optional fields may be missing`() = runTest {
        val repos = repositories {
            json(
                """{"id":"r1","name":"Square Mile","created_by":"u",
                   "created_at":"2026-01-02T03:04:05Z","updated_at":"2026-01-02T03:04:05Z"}"""
            )
        }

        val roaster = repos.roasters.getRoaster(RoasterId("r1")).getOrNull()

        assertEquals("Square Mile", roaster?.name)
        assertNull(roaster?.country)
    }

    @Test
    fun `given a filter when beans are listed then it is sent as query parameters`() = runTest {
        val repos = repositories { json("[$beanJson]") }

        val beans =
            repos.beans.getBeans(
                BeanFilter(
                    roastLevel = RoastLevel.MediumDark,
                    flavorTags = setOf(FlavorTagId("floral"), FlavorTagId("nutty")),
                )
            )

        assertEquals(1, beans.getOrNull()?.size)
        val query = requests.single().url.parameters
        assertEquals("medium_dark", query["roast_level"])
        assertEquals("floral,nutty", query["flavor_tags"])
        assertNull(query["barcode"])
    }

    @Test
    fun `given empty lists when listed then the result is an empty list`() = runTest {
        val repos = repositories { json("[]") }

        assertEquals(emptyList(), repos.roasters.getRoasters().getOrNull())
        assertEquals(emptyList(), repos.beans.getBeans().getOrNull())
        assertEquals(emptyList(), repos.flavorTags.getFlavorTags().getOrNull())
    }

    @Test
    fun `given flavour tags when listed then they are mapped`() = runTest {
        val repos = repositories { json("""[{"id":"nutty_cocoa","name":"Nutty Cocoa"}]""") }

        val tags = repos.flavorTags.getFlavorTags().getOrNull()

        assertEquals("Nutty Cocoa", tags?.single()?.name)
        assertEquals(FlavorTagId("nutty_cocoa"), tags?.single()?.id)
    }

    @Test
    fun `given 401 when a bean is fetched then Unauthorized is returned`() = runTest {
        val repos = repositories { status(HttpStatusCode.Unauthorized) }

        assertEquals(DomainError.Unauthorized, repos.beans.getBean(BeanId("b1")).leftOrNull())
    }

    @Test
    fun `given 403 when roasters are listed then Forbidden is returned`() = runTest {
        val repos = repositories { status(HttpStatusCode.Forbidden) }

        assertEquals(DomainError.Forbidden, repos.roasters.getRoasters().leftOrNull())
    }

    @Test
    fun `given 404 when a bean is fetched then NotFound is returned without throwing`() = runTest {
        val repos = repositories { status(HttpStatusCode.NotFound) }

        assertEquals(DomainError.NotFound, repos.beans.getBean(BeanId("missing")).leftOrNull())
    }

    @Test
    fun `given 422 when listed then Invalid is returned`() = runTest {
        val repos = repositories { status(HttpStatusCode.UnprocessableEntity) }

        assertIs<DomainError.Invalid>(repos.flavorTags.getFlavorTags().leftOrNull())
    }

    @Test
    fun `given 500 when listed then Unavailable is returned`() = runTest {
        val repos = repositories { status(HttpStatusCode.InternalServerError) }

        assertEquals(DomainError.Unavailable(), repos.beans.getBeans().leftOrNull())
    }

    @Test
    fun `given a network failure when listed then Unavailable is returned`() = runTest {
        val repos = repositories { error("connection refused") }

        val result: Either<DomainError, *> = repos.roasters.getRoasters()

        val error = assertIs<DomainError.Unavailable>(result.leftOrNull())
        assertEquals("connection refused", error.cause?.message)
    }

    @Test
    fun `given a failed browser fetch when listed then Unavailable is returned`() = runTest {
        // Ktor's Js engine throws a plain Error, not an Exception.
        val repos = repositories {
            @Suppress("TooGenericExceptionThrown") throw Error("Fail to fetch")
        }

        val error = assertIs<DomainError.Unavailable>(repos.beans.getBeans().leftOrNull())
        assertEquals("Fail to fetch", error.cause?.message)
    }

    @Test
    fun `given a body that does not match the contract when fetched then Unexpected is returned`() =
        runTest {
            val repos = repositories { json("""{"unexpected":true}""") }

            val result = repos.beans.getBean(BeanId("b1"))

            assertIs<DomainError.Unexpected>(result.leftOrNull())
        }

    @Test
    fun `given a fatal error when listed then it is not mistaken for a network failure`() =
        runTest {
            val repos = repositories { throw AssertionError("fatal") }

            assertFailsWith<AssertionError> { repos.beans.getBeans() }
        }
}

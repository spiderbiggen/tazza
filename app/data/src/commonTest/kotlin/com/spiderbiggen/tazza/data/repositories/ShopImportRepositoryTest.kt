package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.ShopImportId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class ShopImportRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()
    private var status = HttpStatusCode.OK
    private var body =
        """{"id":"i","roaster_name":"Kiln","roaster_id":"r","is_complete":false,"beans":[
            {"id":"a","name":"Gesha","origin_country":"Panama","roast_level":"light",
             "flavor_notes":["jasmine"],"is_blend":false,"is_coffee":true,"has_photo":true,
             "existing_id":"b"},
            {"id":"m","name":"Mug","is_blend":false,"is_coffee":false,"has_photo":false}]}"""

    private val koin =
        testKoin(
            MockEngine { request ->
                requests += request
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        )
    private val imports = koin.get<ShopImportRepository>()

    private suspend fun sent() = requests.single().body.toByteArray().decodeToString()

    @Test
    fun `given a shop when read then its products are beans to add`() = runTest {
        val shop = assertNotNull(imports.readShop("kiln.example").getOrNull())

        assertEquals("/api/v1/imports/shopify", requests.single().url.encodedPath)
        assertContains(sent(), "kiln.example")
        assertEquals(ShopImportId("i"), shop.id)
        assertTrue(shop.hasRoaster && !shop.isComplete)
        val (gesha, mug) = shop.products
        assertEquals(BeanId("a"), gesha.bean.id)
        assertEquals(RoastLevel.Light, gesha.bean.roastLevel)
        assertEquals(listOf("jasmine"), gesha.bean.flavorNotes)
        assertEquals(true to true, gesha.isCoffee to gesha.isInCatalog)
        assertEquals(false to false, mug.isCoffee to mug.isInCatalog)
    }

    @Test
    fun `given an import when requested then the server gets more time`() = runTest {
        imports.readShop("kiln.example")

        val timeout = requests.single().getCapabilityOrNull(HttpTimeoutCapability)
        assertEquals(120_000, timeout?.socketTimeoutMillis)
        assertEquals(5_000, timeout?.connectTimeoutMillis)
    }

    @Test
    fun `given a shop that cannot be read when read then the error says why`() = runTest {
        status = HttpStatusCode.UnprocessableEntity
        assertIs<DomainError.Invalid>(imports.readShop("x").leftOrNull())
        status = HttpStatusCode.BadGateway
        assertEquals(DomainError.Unavailable().left(), imports.readShop("x"))
    }

    @Test
    fun `given chosen beans when added then the catalog has changed`() = runTest {
        body = "[]"
        var isChanged = false
        val waiting = launch {
            koin.get<CatalogChanges>().changes.first()
            isChanged = true
        }
        testScheduler.runCurrent()

        val added = imports.addBeans(ShopImportId("i"), "Kiln", setOf(BeanId("a")))
        waiting.join()

        assertTrue(added.isRight() && isChanged)
        assertEquals("/api/v1/imports/shopify/i/commit", requests.single().url.encodedPath)
        assertContains(sent(), "Kiln")
        assertContains(sent(), "\"a\"")
    }

    @Test
    fun `given a preview that is gone when beans are added then it is not found`() = runTest {
        status = HttpStatusCode.NotFound

        val added = imports.addBeans(ShopImportId("i"), "Kiln", setOf(BeanId("a")))

        assertEquals(DomainError.NotFound.left(), added)
    }
}

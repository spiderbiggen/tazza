package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.network.url
import com.spiderbiggen.tazza.data.one
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.Photo
import com.spiderbiggen.tazza.domain.models.PhotoSize
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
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
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ImageRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()

    /** Without the lists that are loaded again after an edit. */
    private val writes
        get() = requests.filter { it.method != HttpMethod.Get }

    private var status = HttpStatusCode.OK
    private var body =
        """{"id":"p","width":1,"height":1,"created_by":"u","created_at":"2026-12-24T00:00:00Z"}"""

    private val koin =
        testKoin(
            MockEngine { request ->
                requests += request
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        )
    private val images = koin.get<ImageRepository>()

    @Test
    fun `given a file when uploaded then it is sent as a form and its id is returned`() = runTest {
        assertEquals(ImageId("p").right(), images.upload("content".encodeToByteArray()))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/api/v1/images", request.url.encodedPath)
        assertEquals("multipart", request.body.contentType?.contentType)
        val form = request.body.toByteArray().decodeToString()
        assertContains(form, "name=\"file\"")
        assertContains(form, "content")
    }

    @Test
    fun `given a refused file when uploaded then it is invalid`() = runTest {
        listOf(413, 415, 422).forEach {
            status = HttpStatusCode.fromValue(it)
            assertIs<DomainError.Invalid>(images.upload(byteArrayOf(1)).leftOrNull())
        }
    }

    @Test
    fun `given a photo when deleted then a used one is refused`() = runTest {
        body = ""
        status = HttpStatusCode.NoContent
        assertTrue(images.delete(ImageId("p")).isRight())
        status = HttpStatusCode.Conflict
        assertEquals(DomainError.InUse.left(), images.delete(ImageId("p")))

        assertEquals("/api/v1/images/p", requests.first().url.encodedPath)
        assertEquals(HttpMethod.Delete, requests.first().method)
    }

    @Test
    fun `given a stored photo when loaded then each size has its own address`() {
        val urls = PhotoSize.entries.map { Photo(ImageId("p"), it).url("http://api.test/") }

        val address = "http://api.test/api/v1/images/p?size="
        assertEquals(listOf("${address}thumb", "${address}full"), urls)
    }

    @Test
    fun `given a photo when a bean or roaster is saved then it is sent and read back`() = runTest {
        val bean =
            Bean(
                BeanId("b"),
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
                photo = ImageId("p"),
            )
        body =
            """{"id":"b","name":"Gesha","is_blend":false,"flavor_notes":[],"flavor_tags":[],
                "image_id":"p","created_by":"u",
                "created_at":"2026-12-24T00:00:00Z","updated_at":"2026-12-24T00:00:00Z"}"""
        val beans = koin.get<BeanRepository>()
        beans.saveBean(bean)
        assertContains(writes.last().body.toByteArray().decodeToString(), """"image_id": "p"""")
        assertEquals(ImageId("p"), koin.one(BeanId("b")).getOrNull()?.photo)

        body =
            """{"id":"r","name":"Kiln","logo_image_id":"p","created_by":"u",
                "created_at":"2026-12-24T00:00:00Z","updated_at":"2026-12-24T00:00:00Z"}"""
        val roasters = koin.get<RoasterRepository>()
        roasters.saveRoaster(Roaster(RoasterId("r"), "Kiln", null, null, logo = ImageId("p")))
        val sent = writes.last().body.toByteArray().decodeToString()
        assertContains(sent, """"logo_image_id": "p"""")
        assertEquals(ImageId("p"), koin.one(RoasterId("r")).getOrNull()?.logo)
    }
}

package com.spiderbiggen.tazza.data.offline

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.network.url
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.models.Photo
import com.spiderbiggen.tazza.domain.models.PhotoSize
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest

class WaitingPhotosTest {
    private val server = FakeServer()
    private val images = server.koin.get<ImageRepository>()
    private val roasters = server.koin.get<RoasterRepository>()
    private val offline = server.koin.get<OfflineEditsRepository>()

    private fun roaster(id: String, logo: ImageId?) =
        Roaster(RoasterId(id), "Manhattan", country = null, website = null, logo = logo)

    private suspend fun offline() {
        server.login()
        server.koin.get<Refresher>().refresh(setOf(DataPart.Bags))
        server.isDown = true
        server.later()
    }

    private suspend fun backOnline() {
        server.isDown = false
        server.later()
        server.sent.clear()
    }

    private suspend fun waitingPhoto(): ImageId =
        assertNotNull(images.upload("content".encodeToByteArray()).getOrNull())

    @Test
    fun `given the server when a photo is added or deleted then it is not kept`() = runTest {
        server.login()

        assertEquals(ImageId("photo1").right(), images.upload(byteArrayOf(1)))
        assertEquals(Unit.right(), images.delete(ImageId("photo1")))

        assertEquals("DELETE /api/v1/images/photo1", server.sent.last().toString())
        assertTrue(server.files.files.isEmpty())
    }

    @Test
    fun `given a device that knows no user when a photo is added offline then it is refused`() =
        runTest {
            server.login()
            server.isDown = true

            assertIs<DomainError.Unavailable>(images.upload(byteArrayOf(1)).leftOrNull())
        }

    @Test
    fun `given a photo added offline when the server returns then it is sent before its roaster`() =
        runTest {
            offline()
            val photo = waitingPhoto()
            assertTrue(photo.isWaiting)
            val shown = Photo(photo, PhotoSize.Thumb)
            assertEquals("file:///${photo.value}", shown.url("http://api.test", server.files))
            roasters.saveRoaster(roaster("r1", photo))
            roasters.saveRoaster(roaster("r2", photo))
            assertEquals(photo, roasters.roasters().first().value.first().logo)

            backOnline()
            assertEquals(Unit.right(), offline.send())

            assertEquals(
                listOf("POST /api/v1/images", "PUT /api/v1/roasters/r1", "PUT /api/v1/roasters/r2"),
                server.sent.map { it.toString() },
            )
            assertEquals(2, server.bodies.count { "\"photo1\"" in it })
            assertTrue(server.files.files.isEmpty())
            val stored = server.store.transaction { rows(RowKind.Roasters.name) }
            assertEquals(2, stored.count { "\"photo1\"" in it })

            // A form that was open all the time still has the old id.
            assertEquals(Unit.right(), roasters.saveRoaster(roaster("r1", photo)))
            assertContains(server.bodies.last(), "\"photo1\"")
            assertEquals(Unit.right(), images.delete(photo))
            assertEquals("DELETE /api/v1/images/photo1", server.sent.last().toString())
        }

    @Test
    fun `given a file that the server refuses when sent then the roaster has no photo`() = runTest {
        offline()
        roasters.saveRoaster(roaster("r1", waitingPhoto()))
        backOnline()
        server.refusals["/api/v1/images"] = listOf(HttpStatusCode.UnprocessableEntity)

        assertEquals(Unit.right(), offline.send())

        assertFalse("waiting-" in server.bodies.single())
        assertEquals(OfflineEdits(refused = 1), offline.edits.value)
        offline.forgetRefused()
        assertEquals(OfflineEdits(), offline.edits.value)
    }

    @Test
    fun `given a server that goes away again when sending then the edit still waits`() = runTest {
        offline()
        roasters.saveRoaster(roaster("r1", waitingPhoto()))
        backOnline()
        server.refusals["/api/v1/images"] = listOf(HttpStatusCode.ServiceUnavailable)

        assertIs<DomainError.Unavailable>(offline.send().leftOrNull())

        assertEquals(OfflineEdits(waiting = 1), offline.edits.value)
        assertEquals(1, server.files.files.size)
    }

    @Test
    fun `given a photo that waits when deleted then only an unused one is`() = runTest {
        offline()
        val used = waitingPhoto()
        val unused = waitingPhoto()
        roasters.saveRoaster(roaster("r1", used))

        assertEquals(DomainError.InUse.left(), images.delete(used))
        assertEquals(Unit.right(), images.delete(unused))

        assertEquals(setOf(used.value), server.files.files.keys)
    }

    @Test
    fun `given an old photo that was never saved when another is added then it is deleted`() =
        runTest {
            offline()
            val old = waitingPhoto()
            server.now += 8.days

            val new = waitingPhoto()

            assertFalse(old.value in server.files.files)
            assertEquals(setOf(new.value), server.files.files.keys)
        }

    @Test
    fun `given edits when they wait or are refused then they are counted and scheduled`() =
        runTest {
            offline()
            roasters.saveRoaster(roaster("r1", null))
            roasters.saveRoaster(roaster("r2", null))
            assertEquals(OfflineEdits(waiting = 2), offline.edits.value)
            assertEquals(2, server.scheduled)

            backOnline()
            server.refusals["/api/v1/roasters/r1"] = listOf(HttpStatusCode.Forbidden)
            offline.send()

            assertEquals(OfflineEdits(refused = 1), offline.edits.value)
        }

    @Test
    fun `given too many requests when a photo is sent then it waits with its roaster`() = runTest {
        offline()
        val photo = waitingPhoto()
        roasters.saveRoaster(roaster("r1", photo))
        backOnline()
        server.refusals["/api/v1/images"] = listOf(HttpStatusCode.TooManyRequests)

        assertEquals(DomainError.TooManyRequests.left(), offline.send())
        assertEquals(setOf(photo.value), server.files.files.keys)

        server.later()
        assertEquals(Unit.right(), offline.send())
        assertTrue(server.files.files.isEmpty())
        assertTrue("photo" in server.bodies.single())
    }
}

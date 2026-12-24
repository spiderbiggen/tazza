package com.spiderbiggen.tazza.data.offline

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest

class SynchronizerTest {
    private val server = FakeServer()
    private val bags = server.koin.get<BagRepository>()
    private val roasters = server.koin.get<RoasterRepository>()

    private fun bag(id: String, notes: String? = null) = Bag(BagId(id), BeanId("b1"), notes = notes)

    private fun row(id: String, notes: String = "server") =
        """{"id":"$id","bean_id":"b1","notes":"$notes",$TIMES}"""

    private suspend fun notes() = bags.getBags().getOrNull()?.associate { it.id.value to it.notes }

    /** An app that has the bag p1 and then loses its server. */
    private suspend fun offline() {
        server.login()
        server.changes = mapOf("bags" to "[${row("p1")}]")
        bags.getBags()
        server.changes = emptyMap()
        server.isDown = true
        server.later()
    }

    private suspend fun backOnline() {
        server.isDown = false
        server.later()
        server.sent.clear()
    }

    @Test
    fun `given several reads at once when loaded then they share one sync`() = runTest {
        server.login()
        server.changes = mapOf("bags" to "[${row("p1")}]")

        val loaded = List(3) { async { bags.getBags() } }.awaitAll()

        assertEquals(List(3) { listOf(bag("p1", "server")).right() }, loaded)
        assertEquals(listOf<String?>(null), server.cursors)
    }

    @Test
    fun `given an earlier sync when synced again then only the changes are fetched and applied`() =
        runTest {
            server.login()
            server.changes = mapOf("bags" to "[${row("p1")},${row("p2")}]")
            bags.getBags()
            val cursor = server.now.toString()
            server.later()
            server.changes =
                mapOf(
                    "bags" to "[${row("p3")}]",
                    "deleted" to """[{"kind":"bag","id":"p1"}]""",
                )

            assertEquals(mapOf("p2" to "server", "p3" to "server"), notes())
            assertEquals(listOf(null, cursor), server.cursors)
        }

    @Test
    fun `given no login when read or written then Unauthorized is returned`() = runTest {
        assertEquals(DomainError.Unauthorized.left(), bags.getBags())
        assertEquals(DomainError.Unauthorized.left(), bags.saveBag(bag("p1")))
    }

    @Test
    fun `given a device that never synced when the server is down then that is returned`() =
        runTest {
            server.login()
            server.isDown = true

            assertIs<DomainError.Unavailable>(bags.getBags().leftOrNull())
        }

    @Test
    fun `given edits without the server when it returns then they are sent in order`() = runTest {
        offline()
        val madeAt = server.now.toString()

        assertEquals(Unit.right(), bags.saveBag(bag("p2", "new")))
        assertEquals(Unit.right(), bags.deleteBag(BagId("p1")))
        assertEquals(mapOf<String, String?>("p2" to "new"), notes())

        backOnline()
        server.changes = mapOf("bags" to "[${row("p2", "new")}]")
        assertEquals(mapOf<String, String?>("p2" to "new"), notes())
        assertEquals(
            listOf("PUT /api/v1/bags/p2", "DELETE /api/v1/bags/p1", "GET /api/v1/sync"),
            server.sent.map { it.toString() },
        )
        assertEquals(listOf<String?>(madeAt, madeAt), server.writes.map { it.editedAt })

        server.later()
        bags.getBags()
        assertEquals(2, server.writes.size)
    }

    @Test
    fun `given a waiting edit when another is made then the first is sent before it`() = runTest {
        offline()
        bags.saveBag(bag("p2"))
        backOnline()

        assertEquals(Unit.right(), bags.saveBag(bag("p3")))

        assertEquals(
            listOf("/api/v1/bags/p2", "/api/v1/bags/p3"),
            server.writes.map { it.path },
        )
    }

    @Test
    fun `given a waiting edit that is refused when synced then the server wins`() = runTest {
        offline()
        bags.saveBag(bag("p1", "mine"))
        bags.saveBag(bag("p2", "mine"))
        backOnline()
        server.refusals["/api/v1/bags/p1"] = listOf(HttpStatusCode.Conflict)
        server.changes = mapOf("bags" to "[${row("p1", "theirs")},${row("p2", "mine")}]")

        assertEquals(mapOf<String, String?>("p1" to "theirs", "p2" to "mine"), notes())
        assertEquals(listOf("/api/v1/bags/p1", "/api/v1/bags/p2"), server.writes.map { it.path })
        assertNull(server.cursors.last())
    }

    @Test
    fun `given a waiting deletion of a row that is gone when synced then that is fine`() = runTest {
        offline()
        bags.deleteBag(BagId("p1"))
        backOnline()
        server.refusals["/api/v1/bags/p1"] = listOf(HttpStatusCode.NotFound)

        assertEquals(emptyMap(), notes())
        assertEquals(1, server.cursors.count { it == null })
    }

    @Test
    fun `given an expired login when the same user logs in again then the edits are sent`() =
        runTest {
            offline()
            bags.saveBag(bag("p2"))
            backOnline()
            server.refusals["/api/v1/bags/p2"] = listOf(HttpStatusCode.Unauthorized)
            assertEquals(DomainError.Unauthorized.left(), bags.getBags())

            server.login("t2")
            assertEquals(setOf("p1", "p2"), notes()?.keys)
            assertEquals(2, server.writes.size)
        }

    @Test
    fun `given waiting edits when another user logs in then nothing of the first is left`() =
        runTest {
            offline()
            bags.saveBag(bag("p2"))
            server.login("t2")
            assertIs<DomainError.Unavailable>(bags.getBags().leftOrNull())

            backOnline()
            server.userId = "u2"
            assertEquals(emptyMap(), notes())
            assertEquals(emptyList(), server.writes)
            assertNull(server.cursors.last())
        }

    @Test
    fun `given the server when it refuses an edit then the user hears it and nothing is stored`() =
        runTest {
            server.login()
            server.refusals["/api/v1/bags/p1"] = listOf(HttpStatusCode.NotFound)

            assertEquals(DomainError.NotFound.left(), bags.saveBag(bag("p1")))
            assertEquals(emptyMap(), notes())
        }

    @Test
    fun `given a clock that is behind when an edit is made then it is sent without a time`() =
        runTest {
            server.login()
            server.refusals["/api/v1/bags/p1"] = listOf(HttpStatusCode.Conflict)

            assertEquals(Unit.right(), bags.saveBag(bag("p1")))
            assertEquals(
                listOf(server.now.toString(), null),
                server.writes.map { it.editedAt },
            )
        }

    @Test
    fun `given no server when a shared row is deleted then it is not stored for later`() = runTest {
        offline()

        assertIs<DomainError.Unavailable>(roasters.deleteRoaster(RoasterId("r1")).leftOrNull())
        assertEquals(emptyList(), server.store.transaction { edits() })
    }

    @Test
    fun `given a row that the app cannot read when loaded then all is fetched again`() = runTest {
        server.login()
        server.changes = mapOf("bags" to "[${row("p1")}]")
        bags.getBags()
        server.store.transaction { putRow("bag", "p2", "{}") }

        assertIs<DomainError.Unexpected>(bags.getBags().leftOrNull())
        server.later()

        assertEquals(setOf("p1"), notes()?.keys)
        assertNull(server.cursors.last())
    }

    @Test
    fun `given a roaster added offline when the catalog is loaded then it is sent before`() =
        runTest {
            offline()
            val roaster = Roaster(RoasterId("r1"), "Manhattan", country = null, website = null)
            roasters.saveRoaster(roaster)
            backOnline()

            roasters.getRoasters()

            assertEquals(
                listOf("PUT /api/v1/roasters/r1", "GET /api/v1/roasters"),
                server.sent.map { it.toString() },
            )
        }

    @Test
    fun `given a known user when the server is down then they are still known until logout`() =
        runTest {
            val auth = server.koin.get<AuthRepository>()
            offline()
            bags.saveBag(bag("p2"))

            assertEquals("anna", auth.getUser().getOrNull()?.name)
            assertIs<DomainError.Unavailable>(auth.logout().leftOrNull())

            assertEquals(DomainError.Unauthorized.left(), bags.getBags())
            server.store.transaction {
                assertEquals(emptyList(), edits())
                assertEquals(emptyList(), rows("bag"))
            }
        }

    @Test
    fun `given waiting edits when logging out with the server then they are sent first`() =
        runTest {
            offline()
            bags.saveBag(bag("p2"))
            backOnline()

            assertEquals(Unit.right(), server.koin.get<AuthRepository>().logout())

            assertEquals(
                listOf("PUT /api/v1/bags/p2", "DELETE /api/v1/auth/tokens/t1"),
                server.writes.map { it.toString() },
            )
        }

    @Test
    fun `given a sync that just failed when the catalog is loaded then the server is not asked`() =
        runTest {
            server.login()
            server.responses["/api/v1/roasters"] =
                """[{"id":"r1","name":"Manhattan","created_by":"u1",$TIMES}]"""
            roasters.getRoasters()
            server.isDown = true
            server.later()
            bags.getBags()
            server.isDown = false
            server.sent.clear()

            assertEquals(1, roasters.getRoasters().getOrNull()?.size)
            assertEquals(emptyList(), server.sent)

            server.later()
            roasters.getRoasters()
            assertEquals(1, server.sent.size)
        }

    @Test
    fun `given too many requests when edits are sent then they wait and keep their order`() =
        runTest {
            offline()
            bags.saveBag(bag("p2", "mine"))
            bags.saveBag(bag("p3", "mine"))
            backOnline()
            server.refusals["/api/v1/bags/p2"] = listOf(HttpStatusCode.TooManyRequests)
            val mine = mapOf<String, String?>("p1" to "server", "p2" to "mine", "p3" to "mine")

            assertEquals(mine, notes())
            assertEquals(listOf("/api/v1/bags/p2"), server.writes.map { it.path })

            server.later()
            assertEquals(mine, notes())
            assertEquals(
                listOf("/api/v1/bags/p2", "/api/v1/bags/p2", "/api/v1/bags/p3"),
                server.writes.map { it.path },
            )
        }

    @Test
    fun `given too many requests when an edit is made then it is stored and sent later`() =
        runTest {
            server.login()
            server.refusals["/api/v1/bags/p1"] = listOf(HttpStatusCode.TooManyRequests)

            assertEquals(Unit.right(), bags.saveBag(bag("p1", "mine")))

            assertEquals(1, server.scheduled)
            server.later()
            server.changes = mapOf("bags" to "[${row("p1", "mine")}]")
            assertEquals(mapOf<String, String?>("p1" to "mine"), notes())
            assertEquals(2, server.writes.size)
        }

    @Test
    fun `given a 403 when edits are sent then only one from the server itself is final`() =
        runTest {
            for (isProxy in listOf(true, false)) {
                offline()
                bags.saveBag(bag("p2", "mine"))
                backOnline()
                server.isRefusedByProxy = isProxy
                server.refusals["/api/v1/bags/p2"] = listOf(HttpStatusCode.Forbidden)

                bags.getBags()
                server.later()
                bags.getBags()

                assertEquals(if (isProxy) 2 else 1, server.writes.size)
            }
        }
}

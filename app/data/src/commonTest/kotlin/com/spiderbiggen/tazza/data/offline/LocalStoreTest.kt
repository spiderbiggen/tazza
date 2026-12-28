package com.spiderbiggen.tazza.data.offline

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

/** What every [LocalStore] must do. */
abstract class LocalStoreTest {
    protected abstract val store: LocalStore

    protected fun edit(id: String, body: String? = "{}") =
        WaitingEdit(
            id,
            "bag",
            "p1",
            body,
            Instant.parse("2026-12-24T08:00:00.5Z"),
        )

    @Test
    fun `given rows of two kinds when read then each kind has its own in order`() = runTest {
        store.transaction {
            putRow("bag", "b", "1")
            putRow("bag", "a", "2")
            putRow("brew", "a", "3")
        }

        store.transaction {
            assertEquals(listOf("1", "2"), rows("bag"))
            assertEquals("3", row("brew", "a"))
            assertNull(row("brew", "b"))
        }
    }

    @Test
    fun `given a stored row when stored again or removed then there is no other`() = runTest {
        store.transaction {
            putRow("bag", "a", "1")
            putRow("bag", "b", "2")
            putRow("bag", "a", "3")
        }
        assertEquals(listOf("2", "3"), store.transaction { rows("bag") })

        store.transaction { removeRow("bag", "a") }
        assertEquals(listOf("2"), store.transaction { rows("bag") })

        store.transaction { removeRows("bag") }
        assertEquals(emptyList(), store.transaction { rows("bag") })
    }

    @Test
    fun `given edits when read then they are complete and the oldest is first`() = runTest {
        store.transaction {
            addEdit(edit("2"))
            addEdit(edit("1", body = null))
            addEdit(edit("3"))
            removeEdit("3")
        }

        assertEquals(
            listOf(edit("2"), edit("1", body = null)),
            store.transaction { edits() },
        )
    }

    @Test
    fun `given a value when set again or to null then it is replaced or removed`() = runTest {
        store.transaction {
            set("cursor", "1")
            set("cursor", "2")
            set("user", "3")
            set("user", null)
        }

        assertEquals("2", store.transaction { get("cursor") })
        assertNull(store.transaction { get("user") })
    }

    @Test
    fun `given a failure in a transaction then nothing of it is stored`() = runTest {
        assertFailsWith<IllegalStateException> {
            store.transaction {
                putRow("bag", "a", "1")
                error("no")
            }
        }

        assertEquals(emptyList(), store.transaction { rows("bag") })
    }

    @Test
    fun `given content when cleared then nothing is left`() = runTest {
        store.transaction {
            putRow("bag", "a", "1")
            addEdit(edit("1"))
            set("cursor", "1")
        }

        store.transaction { clear() }

        store.transaction {
            assertEquals(emptyList(), rows("bag"))
            assertEquals(emptyList(), edits())
            assertNull(get("cursor"))
        }
    }

    @Test
    fun `given an observer when a transaction changes or fails then it only sees new content`() =
        runTest {
            val seen = Channel<List<String>>(Channel.UNLIMITED)
            val observing = launch { store.observe { rows("bag") }.collect(seen::send) }
            assertEquals(emptyList(), seen.receive())

            store.transaction { putRow("bag", "a", "1") }
            assertEquals(listOf("1"), seen.receive())

            assertFailsWith<IllegalStateException> {
                store.transaction {
                    putRow("bag", "b", "failed")
                    error("no")
                }
            }
            store.transaction { putRow("brew", "a", "of another kind") }
            store.transaction {
                removeRows("bag")
                putRow("bag", "a", "1")
            }
            store.transaction { putRow("bag", "c", "2") }
            // The first after the failure, so nothing was seen in between.
            assertEquals(listOf("1", "2"), seen.receive())
            observing.cancel()
        }

    @Test
    fun `given an observer of a value when it is set and cleared then it sees both`() = runTest {
        val seen = Channel<String?>(Channel.UNLIMITED)
        val observing = launch { store.observe { get("cursor") }.collect(seen::send) }
        assertNull(seen.receive())

        store.transaction { set("cursor", "1") }
        assertEquals("1", seen.receive())

        store.transaction { clear() }
        assertNull(seen.receive())
        observing.cancel()
    }
}

class InMemoryLocalStoreTest : LocalStoreTest() {
    override val store = InMemoryLocalStore()
}

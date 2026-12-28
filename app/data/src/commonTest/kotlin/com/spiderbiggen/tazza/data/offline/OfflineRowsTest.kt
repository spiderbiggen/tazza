package com.spiderbiggen.tazza.data.offline

import arrow.core.right
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class OfflineRowsTest {
    private val server = FakeServer()
    private val rows = server.koin.get<RowSource>()

    @Test
    fun `given no server when rows are written then only deleting a shared one cannot wait`() =
        runTest {
            server.login()
            assertEquals(Unit.right(), rows.put(RowKind.Bags, "p1", """{"bean_id":"b1"}"""))
            server.isDown = true

            assertEquals(Unit.right(), rows.put(RowKind.Bags, "p2", """{"bean_id":"b1"}"""))
            assertEquals(Unit.right(), rows.delete(RowKind.Bags, "p1"))
            assertEquals(Unit.right(), rows.put(RowKind.Roasters, "r1", """{"name":"Kiln"}"""))
            assertIs<DomainError.Unavailable>(rows.delete(RowKind.Roasters, "r1").leftOrNull())

            val waiting = server.store.transaction { edits().map { it.kind to it.rowId } }
            assertEquals(listOf("bag" to "p2", "bag" to "p1", "roaster" to "r1"), waiting)
        }
}

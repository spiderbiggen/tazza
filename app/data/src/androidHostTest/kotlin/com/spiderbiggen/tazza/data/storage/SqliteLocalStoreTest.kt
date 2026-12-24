package com.spiderbiggen.tazza.data.storage

import android.app.Application
import com.spiderbiggen.tazza.data.offline.LocalStoreTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SqliteLocalStoreTest : LocalStoreTest() {
    override val store = open()

    private fun open() =
        SqliteLocalStore(RuntimeEnvironment.getApplication() as Application, "test.db")

    @AfterTest fun tearDown() = store.close()

    @Test
    fun `given a stored row and edit when the database is opened again then both are there`() =
        runTest {
            store.transaction {
                putRow("bag", "a", "1")
                addEdit(edit("1"))
            }
            store.close()

            open().use { reopened ->
                assertEquals(listOf("1"), reopened.transaction { rows("bag") })
                assertEquals(listOf(edit("1")), reopened.transaction { edits() })
            }
        }
}

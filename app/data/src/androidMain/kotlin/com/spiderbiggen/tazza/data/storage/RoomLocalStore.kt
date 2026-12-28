package com.spiderbiggen.tazza.data.storage

import android.content.Context
import androidx.room3.Room
import androidx.room3.deferredTransaction
import androidx.room3.immediateTransaction
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.LocalTransaction
import com.spiderbiggen.tazza.data.offline.WaitingEdit
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** A [LocalStore] in the Room database [name] of the app. Make one, for example in Koin. */
class RoomLocalStore(context: Context, name: String = "tazza.db") : LocalStore, AutoCloseable {
    private val database =
        Room.databaseBuilder<LocalDatabase>(context.applicationContext, name)
            .setDriver(AndroidSQLiteDriver())
            .build()

    override suspend fun <T> transaction(block: suspend LocalTransaction.() -> T): T =
        database.useWriterConnection { connection ->
            connection.immediateTransaction { RoomTransaction(database).block() }
        }

    // Room only knows which tables changed, so this reads again after every change in them.
    override fun <T> observe(read: suspend LocalTransaction.() -> T): Flow<T> =
        database.invalidationTracker
            .createFlow("stored_row", "stored_value")
            .conflate()
            .map {
                database.useReaderConnection { connection ->
                    connection.deferredTransaction { RoomTransaction(database).read() }
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun close() = database.close()
}

private class RoomTransaction(database: LocalDatabase) : LocalTransaction {
    private val rows = database.rows()
    private val edits = database.edits()
    private val values = database.values()

    override suspend fun rows(kind: String): List<String> = rows.all(kind)

    override suspend fun row(kind: String, id: String): String? = rows.find(kind, id)

    override suspend fun putRow(kind: String, id: String, json: String) =
        rows.put(StoredRow(kind, id, json))

    override suspend fun removeRow(kind: String, id: String) = rows.delete(kind, id)

    override suspend fun removeRows(kind: String) = rows.deleteAll(kind)

    override suspend fun edits(): List<WaitingEdit> =
        edits.all().map {
            WaitingEdit(it.id, it.kind, it.rowId, it.body, Instant.parse(it.madeAt))
        }

    override suspend fun addEdit(edit: WaitingEdit) =
        edits.add(with(edit) { StoredEdit(id, kind, rowId, body, madeAt.toString()) })

    override suspend fun removeEdit(id: String) = edits.delete(id)

    override suspend fun get(key: String): String? = values.find(key)

    override suspend fun set(key: String, value: String?) =
        if (value == null) values.delete(key) else values.put(StoredText(key, value))

    override suspend fun clear() {
        rows.clear()
        edits.clear()
        values.clear()
    }
}

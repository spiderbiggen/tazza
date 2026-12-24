package com.spiderbiggen.tazza.data.storage

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.LocalTransaction
import com.spiderbiggen.tazza.data.offline.WaitingEdit
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val VERSION = 1

/** A [LocalStore] in the SQLite database [name] of the app. Make one, for example in Koin. */
class SqliteLocalStore(
    context: Context,
    name: String = "tazza.db",
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocalStore, AutoCloseable {
    private val helper = Helper(context.applicationContext, name)

    override suspend fun <T> transaction(block: LocalTransaction.() -> T): T =
        withContext(dispatcher) {
            val database = helper.writableDatabase
            database.beginTransaction()
            try {
                SqliteTransaction(database).block().also { database.setTransactionSuccessful() }
            } finally {
                database.endTransaction()
            }
        }

    override fun close() = helper.close()
}

private class Helper(context: Context, name: String) :
    SQLiteOpenHelper(context, name, null, VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE stored_row (kind TEXT NOT NULL, id TEXT NOT NULL, json TEXT NOT NULL, " +
                "position INTEGER PRIMARY KEY AUTOINCREMENT, UNIQUE (kind, id))"
        )
        db.execSQL(
            "CREATE TABLE waiting_edit (position INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "id TEXT NOT NULL UNIQUE, kind TEXT NOT NULL, row_id TEXT NOT NULL, " +
                "path TEXT NOT NULL, body TEXT, made_at TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE stored_value (name TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)"
        )
    }

    // There is only one version yet.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

private class SqliteTransaction(private val database: SQLiteDatabase) : LocalTransaction {
    override fun rows(kind: String): List<String> =
        database.select("SELECT json FROM stored_row WHERE kind = ? ORDER BY position", kind) {
            it.getString(0)
        }

    override fun row(kind: String, id: String): String? =
        database
            .select("SELECT json FROM stored_row WHERE kind = ? AND id = ?", kind, id) {
                it.getString(0)
            }
            .firstOrNull()

    override fun putRow(kind: String, id: String, json: String) =
        database.replace("stored_row", "kind" to kind, "id" to id, "json" to json)

    override fun removeRow(kind: String, id: String) {
        database.delete("stored_row", "kind = ? AND id = ?", arrayOf(kind, id))
    }

    override fun removeRows(kind: String) {
        database.delete("stored_row", "kind = ?", arrayOf(kind))
    }

    override fun edits(): List<WaitingEdit> =
        database.select(
            "SELECT id, kind, row_id, path, made_at, body FROM waiting_edit ORDER BY position"
        ) {
            var column = 0
            WaitingEdit(
                id = it.getString(column++),
                kind = it.getString(column++),
                rowId = it.getString(column++),
                path = it.getString(column++),
                madeAt = Instant.parse(it.getString(column++)),
                body = it.getString(column),
            )
        }

    override fun addEdit(edit: WaitingEdit) =
        database.replace(
            "waiting_edit",
            "id" to edit.id,
            "kind" to edit.kind,
            "row_id" to edit.rowId,
            "path" to edit.path,
            "body" to edit.body,
            "made_at" to edit.madeAt.toString(),
        )

    override fun removeEdit(id: String) {
        database.delete("waiting_edit", "id = ?", arrayOf(id))
    }

    override fun get(key: String): String? =
        database
            .select("SELECT value FROM stored_value WHERE name = ?", key) { it.getString(0) }
            .firstOrNull()

    override fun set(key: String, value: String?) {
        if (value == null) database.delete("stored_value", "name = ?", arrayOf(key))
        else database.replace("stored_value", "name" to key, "value" to value)
    }

    override fun clear() {
        listOf("stored_row", "waiting_edit", "stored_value").forEach {
            database.delete(it, null, null)
        }
    }
}

private fun <T> SQLiteDatabase.select(
    sql: String,
    vararg arguments: String,
    read: (Cursor) -> T,
): List<T> =
    rawQuery(sql, arguments).use { cursor ->
        buildList { while (cursor.moveToNext()) add(read(cursor)) }
    }

private fun SQLiteDatabase.replace(table: String, vararg values: Pair<String, String?>) {
    val row = ContentValues().apply { values.forEach { (name, value) -> put(name, value) } }
    insertWithOnConflict(table, null, row, SQLiteDatabase.CONFLICT_REPLACE)
}

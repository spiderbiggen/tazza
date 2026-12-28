package com.spiderbiggen.tazza.data.offline

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps everything in memory, for tests. */
class InMemoryLocalStore : LocalStore {
    private val mutex = Mutex()
    private val content = MutableStateFlow(Content())

    override suspend fun <T> transaction(block: suspend LocalTransaction.() -> T): T =
        mutex.withLock {
            val changed = copyOf(content.value)
            changed.block().also { content.value = changed }
        }

    override fun <T> observe(read: suspend LocalTransaction.() -> T): Flow<T> =
        content.map { copyOf(it).read() }.distinctUntilChanged()
}

private class Content(
    val rows: LinkedHashMap<Pair<String, String>, String> = LinkedHashMap(),
    val edits: LinkedHashMap<String, WaitingEdit> = LinkedHashMap(),
    val values: HashMap<String, String> = HashMap(),
) : LocalTransaction {
    override suspend fun rows(kind: String) = rows.filterKeys { it.first == kind }.values.toList()

    override suspend fun row(kind: String, id: String) = rows[kind to id]

    override suspend fun putRow(kind: String, id: String, json: String) {
        // Replacing a row moves it to the end, like in the database.
        rows.remove(kind to id)
        rows[kind to id] = json
    }

    override suspend fun removeRow(kind: String, id: String) {
        rows.remove(kind to id)
    }

    override suspend fun removeRows(kind: String) {
        rows.keys.removeAll { it.first == kind }
    }

    override suspend fun edits() = edits.values.toList()

    override suspend fun addEdit(edit: WaitingEdit) {
        edits[edit.id] = edit
    }

    override suspend fun removeEdit(id: String) {
        edits.remove(id)
    }

    override suspend fun get(key: String) = values[key]

    override suspend fun set(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }

    override suspend fun clear() {
        rows.clear()
        edits.clear()
        values.clear()
    }
}

private fun copyOf(content: Content) =
    Content(
        LinkedHashMap(content.rows),
        LinkedHashMap(content.edits),
        HashMap(content.values),
    )

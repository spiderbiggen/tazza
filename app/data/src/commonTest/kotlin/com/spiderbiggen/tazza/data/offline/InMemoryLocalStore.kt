package com.spiderbiggen.tazza.data.offline

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps everything in memory, for tests. */
class InMemoryLocalStore : LocalStore {
    private val mutex = Mutex()
    private var content = Content()

    override suspend fun <T> transaction(block: LocalTransaction.() -> T): T = mutex.withLock {
        val changed = copyOf(content)
        changed.block().also { content = changed }
    }
}

private class Content(
    val rows: LinkedHashMap<Pair<String, String>, String> = LinkedHashMap(),
    val edits: LinkedHashMap<String, WaitingEdit> = LinkedHashMap(),
    val values: HashMap<String, String> = HashMap(),
) : LocalTransaction {
    override fun rows(kind: String) = rows.filterKeys { it.first == kind }.values.toList()

    override fun row(kind: String, id: String) = rows[kind to id]

    override fun putRow(kind: String, id: String, json: String) {
        // Replacing a row moves it to the end, like in the database.
        rows.remove(kind to id)
        rows[kind to id] = json
    }

    override fun removeRow(kind: String, id: String) {
        rows.remove(kind to id)
    }

    override fun removeRows(kind: String) {
        rows.keys.removeAll { it.first == kind }
    }

    override fun edits() = edits.values.toList()

    override fun addEdit(edit: WaitingEdit) {
        edits[edit.id] = edit
    }

    override fun removeEdit(id: String) {
        edits.remove(id)
    }

    override fun get(key: String) = values[key]

    override fun set(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }

    override fun clear() {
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

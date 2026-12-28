package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.rowJson

/** The rows of this [kind]. Throws a `SerializationException` when the app cannot read one. */
internal suspend fun <T> LocalTransaction.read(kind: RowKind<T>): List<T> =
    rows(kind.name).map { rowJson.decodeFromString(kind.serializer, it) }

/** The row of this [kind] and [id]. Throws like [read]. */
internal suspend fun <T> LocalTransaction.find(kind: RowKind<T>, id: String): T? =
    row(kind.name, id)?.let { rowJson.decodeFromString(kind.serializer, it) }

/** Stores [rows], except those with an edit that waits: the device has the later version. */
internal suspend fun <T> LocalTransaction.store(kind: RowKind<T>, rows: List<T>) {
    val edited = edited(kind.name)
    rows
        .filter { kind.id(it) !in edited }
        .forEach { putRow(kind.name, kind.id(it), rowJson.encodeToString(kind.serializer, it)) }
}

/**
 * Like [store], and removes the rows that are not in [rows]. Mostly they are the same as before.
 */
internal suspend fun <T> LocalTransaction.replaceAll(kind: RowKind<T>, rows: List<T>) {
    val edited = edited(kind.name).mapNotNull { id -> row(kind.name, id)?.let { id to it } }
    if (get(StoredValue.LOADED + kind.name) == null) set(StoredValue.LOADED + kind.name, "true")
    if (get(StoredValue.UNREADABLE + kind.name) != null)
        set(StoredValue.UNREADABLE + kind.name, null)
    val json = rows.map { rowJson.encodeToString(kind.serializer, it) }
    if (edited.isEmpty() && rows(kind.name) == json) return
    removeRows(kind.name)
    store(kind, rows)
    edited.forEach { (id, json) -> putRow(kind.name, id, json) }
}

private suspend fun LocalTransaction.edited(kind: String): Set<String> =
    edits().filter { it.kind == kind }.map { it.rowId }.toSet()

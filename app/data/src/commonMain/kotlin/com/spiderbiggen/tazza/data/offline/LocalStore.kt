package com.spiderbiggen.tazza.data.offline

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * What this device keeps to work without the server: rows as the API has them, the edits that wait
 * to be sent, and a few values. It outlives the app. An entry point that has one binds it for
 * [offlineModule].
 */
interface LocalStore {
    /** Runs [block], whose changes are stored together or not at all. Only one runs at a time. */
    suspend fun <T> transaction(block: suspend LocalTransaction.() -> T): T

    /**
     * What [read] gives now, and again each time a transaction changed that. It only reads, and
     * never waits for more than a transaction.
     */
    fun <T> observe(read: suspend LocalTransaction.() -> T): Flow<T>
}

/** What can be done with a [LocalStore]. A row is JSON, and belongs to a kind such as "bag". */
interface LocalTransaction {
    /** The rows of this [kind], in the order in which they were stored. */
    suspend fun rows(kind: String): List<String>

    suspend fun row(kind: String, id: String): String?

    /** Stores a row, or replaces the one with this [id]. */
    suspend fun putRow(kind: String, id: String, json: String)

    suspend fun removeRow(kind: String, id: String)

    suspend fun removeRows(kind: String)

    /** The edits that wait, the oldest first. */
    suspend fun edits(): List<WaitingEdit>

    suspend fun addEdit(edit: WaitingEdit)

    suspend fun removeEdit(id: String)

    suspend operator fun get(key: String): String?

    /** Stores a [value], or removes it when that is null. */
    suspend operator fun set(key: String, value: String?)

    /** Removes everything. */
    suspend fun clear()
}

/**
 * An edit of the row [rowId] that the user made at [madeAt] and the server does not have. The
 * [body] is the request to replace the row, or null to delete it. The [id] is its own.
 */
data class WaitingEdit(
    val id: String,
    val kind: String,
    val rowId: String,
    val body: String?,
    val madeAt: Instant,
)

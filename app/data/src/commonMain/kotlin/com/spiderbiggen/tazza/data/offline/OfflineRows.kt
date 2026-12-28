package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlinx.serialization.SerializationStrategy

/** The rows that the repositories read and write, which also works without the server. */
internal class OfflineRows(
    private val store: LocalStore,
    private val synchronizer: Synchronizer,
    /** What is on this device, without asking the server. */
    val stored: StoredRows,
) {
    /** Replaces the shared rows by those that [load] gives. */
    suspend fun <T> refresh(
        kind: RowKind<T>,
        load: suspend () -> HttpResponse<List<T>>,
    ): Either<DomainError, Unit> = refreshWith(kind, load) { rows -> replaceAll(kind, rows) }

    /** Replaces one shared row by the one that [load] gives, or removes it when it is gone. */
    suspend fun <T : Any> refreshRow(
        kind: RowKind<T>,
        id: String,
        load: suspend () -> HttpResponse<T>,
    ): Either<DomainError, Unit> =
        refreshWith(kind, load) { row -> store(kind, listOf(row)) }
            .onLeft { error ->
                if (error == DomainError.NotFound) store.transaction { removeRow(kind.name, id) }
            }

    /**
     * Stores what [load] gives with [save]. An answer that may be older than an edit by this app is
     * not stored, or a row that was just added would disappear. It is requested again.
     */
    private suspend fun <A : Any> refreshWith(
        kind: RowKind<*>,
        load: suspend () -> HttpResponse<A>,
        attemptsLeft: Int = MAX_ATTEMPTS,
        save: suspend LocalTransaction.(A) -> Unit,
    ): Either<DomainError, Unit> {
        var before = 0
        val isStored = fetch {
            before = store.transaction { synchronizer.sharedEdits.of(kind) }
            load()
        }
            .map { answer ->
                store.transaction {
                    val isCurrent = synchronizer.sharedEdits.of(kind) == before
                    if (isCurrent) save(answer)
                    isCurrent
                }
            }
        return isStored.flatMap {
            when {
                it -> Unit.right()
                attemptsLeft > 1 -> refreshWith(kind, load, attemptsLeft - 1, save)
                else -> DomainError.Unavailable().left()
            }
        }
    }

    /** Stores a row that the user edited, by sending these [fields] to the server or later. */
    suspend fun <T> put(
        kind: RowKind<*>,
        id: String,
        serializer: SerializationStrategy<T>,
        fields: T,
    ): Either<DomainError, Unit> = edit(kind, id, rowJson.encodeToString(serializer, fields))

    /** Deletes a row. For a shared one the server has to answer whether that is allowed. */
    suspend fun delete(kind: RowKind<*>, id: String): Either<DomainError, Unit> =
        edit(kind, id, body = null, canWait = !kind.isShared)

    private suspend fun edit(
        kind: RowKind<*>,
        id: String,
        body: String?,
        canWait: Boolean = true,
    ): Either<DomainError, Unit> = synchronizer.edit(kind, id, body, canWait)

    /**
     * Sends the edits that wait first, or [call] misses what the user just added. When that shows
     * that the server is gone, there is no use in waiting for another request.
     */
    private suspend fun <T : Any> fetch(
        call: suspend () -> HttpResponse<T>
    ): Either<DomainError, T> {
        val error = synchronizer.sendWaiting().leftOrNull()
        return if (error?.isTemporary == true) error.left() else apiCall(call) { it }
    }

    private companion object {
        /** More edits than this during a request are not made by hand. */
        const val MAX_ATTEMPTS = 3
    }
}

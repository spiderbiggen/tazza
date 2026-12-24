package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy

/** The rows that the repositories read and write, which also works without the server. */
internal class OfflineRows(
    private val store: LocalStore,
    private val synchronizer: Synchronizer,
    private val owner: StoreOwner,
) {
    /** The user's own rows. Without the server they are as they were after the last sync. */
    suspend fun <T> personal(kind: RowKind<T>): Either<DomainError, List<T>> =
        synchronizer
            .sync()
            .fold(
                { error ->
                    val isEnough = error is DomainError.Unavailable && owner.hasRows()
                    if (isEnough) Unit.right() else error.left()
                },
                { it.right() },
            )
            .flatMap { stored(kind) }

    /**
     * The shared rows that [load] gives. Without the server they are as they were when they were
     * last loaded, with those that the user's own rows refer to.
     */
    suspend fun <T> shared(
        kind: RowKind<T>,
        load: suspend () -> HttpResponse<List<T>>,
    ): Either<DomainError, List<T>> {
        return fetch(load)
            .fold(
                { error ->
                    if (error !is DomainError.Unavailable) error.left()
                    else stored(kind).flatMap { if (it.isEmpty()) error.left() else it.right() }
                },
                { rows ->
                    store.transaction { replaceAll(kind, rows) }
                    stored(kind)
                },
            )
    }

    /** The shared row that [load] gives, or without the server the one on this device. */
    suspend fun <T : Any> sharedRow(
        kind: RowKind<T>,
        id: String,
        load: suspend () -> HttpResponse<T>,
    ): Either<DomainError, T> {
        val loaded = fetch(load)
        loaded.onRight { row -> store.transaction { store(kind, listOf(row)) } }
        val error = loaded.leftOrNull()
        return if (error != null && error !is DomainError.Unavailable) error.left()
        else
            stored(kind).flatMap { rows ->
                rows.find { kind.id(it) == id }?.right() ?: (error ?: DomainError.NotFound).left()
            }
    }

    /** Stores a row that the user edited, by sending these [fields] to the server or later. */
    suspend fun <T> put(
        kind: RowKind<*>,
        id: String,
        serializer: SerializationStrategy<T>,
        fields: T,
    ): Either<DomainError, Unit> =
        synchronizer.edit(kind, id, rowJson.encodeToString(serializer, fields))

    /** Deletes one of the user's own rows. */
    suspend fun deletePersonal(kind: RowKind<*>, id: String): Either<DomainError, Unit> =
        synchronizer.edit(kind, id, body = null)

    /** Deletes a shared row. Only the server knows whether that is allowed, so it has to answer. */
    suspend fun deleteShared(kind: RowKind<*>, id: String): Either<DomainError, Unit> =
        synchronizer.edit(kind, id, body = null, canWait = false)

    /**
     * Sends the edits that wait first, or [call] misses what the user just added. When that shows
     * that the server is gone, there is no use in waiting for another request.
     */
    private suspend fun <T : Any> fetch(
        call: suspend () -> HttpResponse<T>
    ): Either<DomainError, T> {
        val error = synchronizer.sendWaiting().leftOrNull()
        return if (error is DomainError.Unavailable) error.left() else apiCall(call) { it }
    }

    private suspend fun <T> stored(kind: RowKind<T>): Either<DomainError, List<T>> =
        try {
            store.transaction { read(kind) }.right()
        } catch (e: SerializationException) {
            // Another version of the app stored them. The next sync fetches them again.
            store.transaction {
                removeRows(kind.name)
                set(StoredValue.CURSOR, null)
            }
            DomainError.Unexpected(e).left()
        }
}

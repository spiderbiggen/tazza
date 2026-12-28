package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowOwner
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

/**
 * The rows on this device, as they are now and each time they change. Reading them never asks the
 * server and never waits for a request.
 */
internal class StoredRows(
    private val store: LocalStore,
    private val synchronizer: Synchronizer,
    private val tokens: TokenStore,
) {
    fun <T> rows(kind: RowKind<T>): Flow<Stored<List<T>>> =
        when (kind.owner) {
            RowOwner.User -> personal(kind)
            RowOwner.Everyone -> shared(kind)
            RowOwner.App -> builtIn(kind)
        }

    /**
     * The user's own rows on this device. There are none while it is not known whether they are of
     * the user who is logged in, and they are complete once a sync has brought them.
     */
    private fun <T> personal(kind: RowKind<T>): Flow<Stored<List<T>>> =
        combine(
                tokens.tokens.map { it?.id?.value }.distinctUntilChanged(),
                observe(kind) { rows -> OwnedRows(rows, get(StoredValue.TOKEN), isSynced(kind)) },
            ) { login, stored ->
                if (login != null && stored.owner == login) Stored(stored.rows, stored.isSynced)
                else Stored(emptyList(), isComplete = false)
            }
            .distinctUntilChanged()

    /**
     * The shared rows on this device. They are complete once [OfflineRows.refresh] has loaded them
     * all; before that there can be some that the user's own rows refer to.
     */
    private fun <T> shared(kind: RowKind<T>): Flow<Stored<List<T>>> =
        observe(kind) { rows -> Stored(rows, get(StoredValue.LOADED + kind.name) != null) }

    /** Built-in rows, which come both with a sync and with [OfflineRows.refresh]. */
    private fun <T> builtIn(kind: RowKind<T>): Flow<Stored<List<T>>> =
        observe(kind) { rows ->
            Stored(rows, isSynced(kind) || get(StoredValue.LOADED + kind.name) != null)
        }

    private suspend fun LocalTransaction.isSynced(kind: RowKind<*>): Boolean =
        get(StoredValue.HAS_SYNCED) != null && get(StoredValue.UNREADABLE + kind.name) == null

    /** What [transform] makes of the rows of this [kind], each time something changed. */
    private fun <T, R : Any> observe(
        kind: RowKind<T>,
        transform: suspend LocalTransaction.(List<T>) -> R,
    ): Flow<R> = channelFlow {
        store
            .observe {
                try {
                    transform(read(kind))
                } catch (@Suppress("SwallowedException") e: SerializationException) {
                    null
                }
            }
            .collect { if (it == null) replaceUnreadable(kind) else send(it) }
    }

    /**
     * Another version of the app stored rows that this one cannot read. They are removed, and
     * fetched again in the background, because the flow must not wait for the server.
     */
    private suspend fun ProducerScope<*>.replaceUnreadable(kind: RowKind<*>) {
        store.transaction {
            try {
                // A refresh may have replaced them already.
                read(kind)
            } catch (@Suppress("SwallowedException") e: SerializationException) {
                removeRows(kind.name)
                set(StoredValue.LOADED + kind.name, null)
                set(StoredValue.UNREADABLE + kind.name, "true")
                set(StoredValue.CURSOR, null)
            }
        }
        launch { synchronizer.syncAgain() }
    }

    private data class OwnedRows<T>(val rows: List<T>, val owner: String?, val isSynced: Boolean)
}

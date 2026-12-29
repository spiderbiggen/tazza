package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import com.spiderbiggen.tazza.data.api.client.SyncApi
import com.spiderbiggen.tazza.data.api.model.SyncChanges
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.models.TokenId
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The parts of the API that a [Synchronizer] uses. */
internal class SyncClient(
    val changes: SyncApi,
    val edits: EditSender,
    val photos: WaitingPhotos,
)

/** The clocks that a [Synchronizer] uses, to set in tests. */
internal class SyncTime(
    val clock: Clock = Clock.System,
    val source: TimeSource = TimeSource.Monotonic,
)

/**
 * Keeps the rows in [store] the same as those on the server. It does one thing at a time, so that
 * edits arrive in the order in which they were made.
 */
@OptIn(ExperimentalUuidApi::class)
internal class Synchronizer(
    private val store: LocalStore,
    private val client: SyncClient,
    private val owner: StoreOwner,
    private val later: SendLater,
    private val time: SyncTime = SyncTime(),
) {
    private class Attempt(
        val token: TokenId,
        val result: Either<DomainError, Unit>,
        val at: TimeMark,
    )

    private val mutex = Mutex()
    private var latest: Attempt? = null

    val sharedEdits = EditCounts()
    private val mutableEdits = MutableStateFlow(OfflineEdits())

    /** How many edits wait or were refused. It is known once the store was used. */
    val offlineEdits: StateFlow<OfflineEdits> = mutableEdits.asStateFlow()

    /**
     * Sends the edits that wait and fetches what changed. The reads of one screen share a sync, so
     * one that just ran is not repeated.
     */
    suspend fun sync(): Either<DomainError, Unit> = exclusively {
        val token = owner.login() ?: return@exclusively DomainError.Unauthorized.left()
        recentResult(token)
            ?: either {
                owner.check(token).bind()
                sendEdits().bind()
                fetchChanges().bind()
            }
                .also { remember(token, it) }
    }

    /**
     * Sends the edits that wait, unless the server was just unreachable. Afterwards the store is
     * that of the user who is logged in now, so what is stored next stays.
     */
    suspend fun sendWaiting(): Either<DomainError, Unit> = exclusively {
        val token = owner.login() ?: return@exclusively Unit.right()
        recentResult(token)?.onLeft {
            return@exclusively it.left()
        }
        either {
            owner.check(token).bind()
            sendEdits().bind()
        }
            .onLeft { remember(token, it.left()) }
    }

    /**
     * Replaces the row of this [kind] and [id], or deletes it when [body] is null. When the server
     * cannot be reached the edit waits, unless [canWait] is false.
     */
    suspend fun edit(
        kind: RowKind<*>,
        id: String,
        body: String?,
        canWait: Boolean = true,
    ): Either<DomainError, Unit> = exclusively {
        either {
            val token = owner.login() ?: raise(DomainError.Unauthorized)
            owner.check(token).bind()
            val edit =
                WaitingEdit(
                    id = Uuid.random().toString(),
                    kind = kind.name,
                    rowId = id,
                    body = body,
                    madeAt = time.clock.now(),
                )
            sendEdits()
                .flatMap { client.photos.upload(edit) }
                .flatMap { client.edits.sendNow(it) }
                .fold(
                    ifLeft = { error ->
                        if (error.isTemporary) remember(token, error.left())
                        if (!canWait || !error.isTemporary) raise(error)
                        store.transaction {
                            addEdit(edit)
                            apply(edit, server = null)
                            sharedEdits.add(edit)
                        }
                        later.schedule()
                    },
                    ifRight = { row ->
                        // The server can be reached again.
                        latest = latest?.takeIf { it.result.isRight() }
                        store.transaction {
                            apply(edit, row)
                            sharedEdits.add(edit)
                        }
                    },
                )
        }
    }

    /** Like [sync], also when one just ran. */
    suspend fun syncAgain(): Either<DomainError, Unit> {
        exclusively { latest = null }
        return sync()
    }

    /** Forgets everything, for when the user logs out. */
    suspend fun clear() = exclusively {
        latest = null
        store.transaction { clear() }
        client.photos.clear()
    }

    /** Stops counting the edits that were refused until now. */
    suspend fun forgetRefused() = exclusively {
        store.transaction { set(StoredValue.REFUSED, null) }
    }

    private suspend fun <T> exclusively(block: suspend () -> T): T = mutex.withLock {
        try {
            block()
        } finally {
            withContext(NonCancellable) {
                mutableEdits.value = store.transaction { offlineEdits() }
            }
        }
    }

    private fun recentResult(token: TokenId): Either<DomainError, Unit>? =
        latest?.takeIf { it.token == token && it.at.elapsedNow() < SHARED_FOR }?.result

    private fun remember(token: TokenId, result: Either<DomainError, Unit>) {
        latest = Attempt(token, result, time.source.markNow())
    }

    /**
     * Sends each edit until one cannot be delivered. An edit that the server refuses is dropped.
     */
    private suspend fun sendEdits(): Either<DomainError, Unit> = either {
        store
            .transaction { edits() }
            .forEach { edit ->
                val sent = client.photos.upload(edit).flatMap { client.edits.send(it) }
                val error = sent.leftOrNull()
                if (error?.keepsEdit == true) raise(error)
                store.transaction {
                    finish(edit, sent)
                    sharedEdits.add(edit)
                }
            }
    }

    private suspend fun fetchChanges(): Either<DomainError, Unit> = either {
        val since = store.transaction { get(StoredValue.CURSOR) }?.let(Instant::parse)
        val changes = apiCall({ client.changes.getChanges(since) }) { it }.bind()
        store.transaction {
            storePersonal(changes, isFirst = since == null)
            store(RowKind.SharedRecipes, changes.sharedRecipes)
            store(RowKind.SharedMethods, changes.sharedMethods)
            store(RowKind.Beans, changes.beans)
            store(RowKind.Roasters, changes.roasters)
            store(RowKind.Grinders, changes.grinders)
            store(RowKind.Brewers, changes.brewers)
            set(StoredValue.CURSOR, changes.cursor.toString())
            set(StoredValue.HAS_SYNCED, "true")
        }
    }

    private companion object {
        val SHARED_FOR = 2.seconds
    }
}

/**
 * How often this app edited the rows of a kind. When that differs before and after a request for
 * them, the answer may be older than the edit. Only use it in a transaction of the store.
 */
internal class EditCounts {
    private val counts = mutableMapOf<String, Int>()

    fun of(kind: RowKind<*>): Int = counts[kind.name] ?: 0

    fun add(edit: WaitingEdit) {
        counts[edit.kind] = (counts[edit.kind] ?: 0) + 1
    }
}

/** The names of the values that a [Synchronizer] keeps in a [LocalStore]. */
internal object StoredValue {
    /** The user that the store belongs to. */
    const val USER = "user"

    /** The id of the login for which that was checked. */
    const val TOKEN = "token_id"

    /** Where the next sync continues. Without it, everything is fetched. */
    const val CURSOR = "cursor"

    /** Set once the store has all rows of the user. */
    const val HAS_SYNCED = "has_synced"

    /** Followed by the name of a kind: set once all rows of it were loaded. */
    const val LOADED = "loaded:"

    /**
     * Followed by the name of a kind: set when its rows were removed because nobody can read them.
     */
    const val UNREADABLE = "unreadable:"

    /** How many edits the server refused since the user last looked. */
    const val REFUSED = "refused"
}

/** Stores the user's own rows. The first time [changes] has all of them, and later what changed. */
private suspend fun LocalTransaction.storePersonal(changes: SyncChanges, isFirst: Boolean) {
    suspend fun <T> save(kind: RowKind<T>, rows: List<T>) =
        if (isFirst) replaceAll(kind, rows) else store(kind, rows)
    save(RowKind.Bags, changes.bags)
    save(RowKind.Brews, changes.brews)
    save(RowKind.Recipes, changes.recipes)
    save(RowKind.Methods, changes.methods)
    save(RowKind.UserGrinders, changes.userGrinders)
    save(RowKind.UserBrewers, changes.userBrewers)
    save(RowKind.References, changes.grindReferences)
    if (!isFirst) changes.deleted.forEach { removeRow(it.kind, it.id) }
}

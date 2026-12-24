package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.client.SyncApi
import com.spiderbiggen.tazza.data.api.model.Me
import com.spiderbiggen.tazza.data.api.model.SyncChanges
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.TokenId
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The parts of the API that a [Synchronizer] uses. */
internal class SyncClient(val changes: SyncApi, val auth: AuthApi, val edits: EditSender)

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
    private val tokens: TokenStore,
    private val time: SyncTime = SyncTime(),
) {
    private class Attempt(
        val token: TokenId,
        val result: Either<DomainError, Unit>,
        val at: TimeMark,
    )

    private val mutex = Mutex()
    private var latest: Attempt? = null

    /**
     * Sends the edits that wait and fetches what changed. The reads of one screen share a sync, so
     * one that just ran is not repeated.
     */
    suspend fun sync(): Either<DomainError, Unit> = mutex.withLock {
        val token = tokens.get()?.id ?: return@withLock DomainError.Unauthorized.left()
        recentResult(token)
            ?: either {
                checkUser(token).bind()
                sendEdits().bind()
                fetchChanges().bind()
            }
                .also { remember(token, it) }
    }

    /** True when the store has the rows of the user who is logged in now. */
    suspend fun hasRows(): Boolean {
        val token = tokens.get()?.id ?: return false
        return store.transaction { belongsTo(token) && get(StoredValue.HAS_SYNCED) != null }
    }

    /** The user who is logged in now, if this device knows them. */
    suspend fun knownUser(): Me? {
        val token = tokens.get()?.id ?: return null
        return store.transaction { if (belongsTo(token)) user() else null }
    }

    /**
     * Sends the edits that wait, unless the server was just unreachable. Afterwards the store is
     * that of the user who is logged in now, so what is stored next stays.
     */
    suspend fun sendWaiting(): Either<DomainError, Unit> = mutex.withLock {
        val token = tokens.get()?.id ?: return@withLock Unit.right()
        recentResult(token)?.onLeft {
            return@withLock it.left()
        }
        either {
            checkUser(token).bind()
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
    ): Either<DomainError, Unit> = mutex.withLock {
        either {
            val token = tokens.get()?.id ?: raise(DomainError.Unauthorized)
            checkUser(token).bind()
            val path = "${kind.path}/$id"
            val edit =
                WaitingEdit(
                    id = Uuid.random().toString(),
                    kind = kind.name,
                    rowId = id,
                    path = path,
                    body = body,
                    madeAt = time.clock.now(),
                )
            sendEdits()
                .fold({ it.left() }) { client.edits.sendNow(edit) }
                .fold(
                    ifLeft = { error ->
                        if (error is DomainError.Unavailable) remember(token, error.left())
                        if (!canWait || error !is DomainError.Unavailable) raise(error)
                        store.transaction {
                            addEdit(edit)
                            apply(edit, server = null)
                        }
                    },
                    ifRight = { row ->
                        // The server can be reached again.
                        latest = latest?.takeIf { it.result.isRight() }
                        store.transaction { apply(edit, row) }
                    },
                )
        }
    }

    /** Forgets everything, for when the user logs out. */
    suspend fun clear() = mutex.withLock {
        latest = null
        store.transaction { clear() }
    }

    private fun recentResult(token: TokenId): Either<DomainError, Unit>? =
        latest?.takeIf { it.token == token && it.at.elapsedNow() < SHARED_FOR }?.result

    private fun remember(token: TokenId, result: Either<DomainError, Unit>) {
        latest = Attempt(token, result, time.source.markNow())
    }

    /** Makes sure that the store belongs to the user of this [token]. */
    private suspend fun checkUser(token: TokenId): Either<DomainError, Unit> = either {
        if (store.transaction { belongsTo(token) }) return@either
        val user = apiCall(client.auth::getMe) { it }.bind()
        store.transaction {
            if (user()?.id != user.id) clear()
            set(StoredValue.USER, rowJson.encodeToString(Me.serializer(), user))
            set(StoredValue.TOKEN, token.value)
        }
    }

    /**
     * Sends each edit until one cannot be delivered. An edit that the server refuses is dropped.
     */
    private suspend fun sendEdits(): Either<DomainError, Unit> = either {
        store
            .transaction { edits() }
            .forEach { edit ->
                val sent = client.edits.send(edit)
                val error = sent.leftOrNull()
                if (error is DomainError.Unavailable || error is DomainError.Unauthorized)
                    raise(error)
                store.transaction {
                    removeEdit(edit.id)
                    val isDeleted = edit.body == null && error is DomainError.NotFound
                    // The device has a row that the server does not, so everything is fetched
                    // again.
                    if (error != null && !isDeleted) set(StoredValue.CURSOR, null)
                }
            }
    }

    private suspend fun fetchChanges(): Either<DomainError, Unit> = either {
        val since = store.transaction { get(StoredValue.CURSOR) }?.let(Instant::parse)
        val changes = apiCall({ client.changes.getChanges(since) }) { it }.bind()
        store.transaction {
            if (since == null) replacePersonal(changes) else storePersonal(changes)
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
}

private suspend fun LocalTransaction.belongsTo(token: TokenId): Boolean =
    get(StoredValue.TOKEN) == token.value

/** The user that the store belongs to. */
internal suspend fun LocalTransaction.user(): Me? =
    get(StoredValue.USER)?.let { rowJson.decodeFromString(Me.serializer(), it) }

private suspend fun LocalTransaction.replacePersonal(changes: SyncChanges) {
    replaceAll(RowKind.Bags, changes.bags)
    replaceAll(RowKind.Brews, changes.brews)
    replaceAll(RowKind.Recipes, changes.recipes)
    replaceAll(RowKind.Methods, changes.methods)
    replaceAll(RowKind.UserGrinders, changes.userGrinders)
    replaceAll(RowKind.UserBrewers, changes.userBrewers)
    replaceAll(RowKind.References, changes.grindReferences)
}

private suspend fun LocalTransaction.storePersonal(changes: SyncChanges) {
    store(RowKind.Bags, changes.bags)
    store(RowKind.Brews, changes.brews)
    store(RowKind.Recipes, changes.recipes)
    store(RowKind.Methods, changes.methods)
    store(RowKind.UserGrinders, changes.userGrinders)
    store(RowKind.UserBrewers, changes.userBrewers)
    store(RowKind.References, changes.grindReferences)
    changes.deleted.forEach { removeRow(it.kind, it.id) }
}

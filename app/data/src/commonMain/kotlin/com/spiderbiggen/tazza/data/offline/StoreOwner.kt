package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.model.Me
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.data.rows.rowJson
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.TokenId
import com.spiderbiggen.tazza.domain.repositories.TokenStore

/** Sees to it that [store] only has rows of the user who is logged in. */
internal class StoreOwner(
    private val store: LocalStore,
    private val auth: AuthApi,
    private val tokens: TokenStore,
) {
    /** The login of the user, or null when there is none. */
    suspend fun login(): TokenId? = tokens.get()?.id

    /** True when the store has the rows of the user who is logged in now. */
    suspend fun hasRows(): Boolean {
        val token = login() ?: return false
        return store.transaction { belongsTo(token) && get(StoredValue.HAS_SYNCED) != null }
    }

    /** The user who is logged in now, if this device knows them. */
    suspend fun knownUser(): Me? {
        val token = login() ?: return null
        return store.transaction { if (belongsTo(token)) user() else null }
    }

    /** Empties the store when it belongs to another user than the one of this [token]. */
    suspend fun check(token: TokenId): Either<DomainError, Unit> = either {
        if (store.transaction { belongsTo(token) }) return@either
        val user = apiCall(auth::getMe) { it }.bind()
        store.transaction {
            if (user()?.id != user.id) clear()
            set(StoredValue.USER, rowJson.encodeToString(Me.serializer(), user))
            set(StoredValue.TOKEN, token.value)
        }
    }
}

private suspend fun LocalTransaction.belongsTo(token: TokenId): Boolean =
    get(StoredValue.TOKEN) == token.value

/** The user that the store belongs to. */
internal suspend fun LocalTransaction.user(): Me? =
    get(StoredValue.USER)?.let { rowJson.decodeFromString(Me.serializer(), it) }

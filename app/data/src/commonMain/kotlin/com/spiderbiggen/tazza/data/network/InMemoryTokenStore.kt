package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlin.concurrent.Volatile

/**
 * Keeps the token in memory only, so it is gone when the app closes. It backs tests, and stays
 * empty in a browser, where the login is a cookie.
 */
class InMemoryTokenStore : TokenStore {
    @Volatile private var token: AuthToken? = null

    override suspend fun get(): AuthToken? = token

    override suspend fun save(token: AuthToken) {
        this.token = token
    }

    override suspend fun clear() {
        token = null
    }
}

package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlin.concurrent.Volatile

/**
 * Keeps the token in memory only, so it is gone when the app or page closes. This is what the Wasm
 * admin view uses for now (browser storage is readable by any script on the page), and it backs
 * tests.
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

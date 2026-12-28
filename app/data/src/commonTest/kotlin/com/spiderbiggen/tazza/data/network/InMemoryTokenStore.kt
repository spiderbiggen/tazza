package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keeps the token in memory only. */
class InMemoryTokenStore : TokenStore {
    private val mutableTokens = MutableStateFlow<AuthToken?>(null)
    override val tokens: Flow<AuthToken?> = mutableTokens.asStateFlow()

    override suspend fun get(): AuthToken? = mutableTokens.value

    override suspend fun save(token: AuthToken) {
        mutableTokens.value = token
    }

    override suspend fun clear() {
        mutableTokens.value = null
    }
}

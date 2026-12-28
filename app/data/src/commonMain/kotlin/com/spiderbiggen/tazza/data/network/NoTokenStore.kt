package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * For a browser, where the login is a cookie that the page cannot read. There is never a token, so
 * requests have no `Authorization` header and the server reads the cookie.
 */
internal object NoTokenStore : TokenStore {
    override val tokens: Flow<AuthToken?> = flowOf(null)

    override suspend fun get(): AuthToken? = null

    override suspend fun save(token: AuthToken) = Unit

    override suspend fun clear() = Unit
}

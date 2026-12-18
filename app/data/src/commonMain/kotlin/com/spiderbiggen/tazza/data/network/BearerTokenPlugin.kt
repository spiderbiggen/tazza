package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders

/**
 * Adds `Authorization: Bearer <token>` to every request while [TokenStore] holds a token, and
 * nothing otherwise, so catalog reads work anonymously. The token is read per request, so logging
 * out takes effect at once. It is never logged.
 */
internal fun bearerTokenPlugin(tokenStore: TokenStore) =
    createClientPlugin("TazzaBearerToken") {
        onRequest { request, _ ->
            tokenStore.get()?.let {
                request.headers.append(HttpHeaders.Authorization, "Bearer ${it.secret}")
            }
        }
    }

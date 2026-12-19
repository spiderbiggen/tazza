package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.data.api.infrastructure.ApiClient
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json

/**
 * The one HTTP client shared by the generated APIs: JSON with the generated client's settings and
 * the bearer token from [tokenStore]. Deliberately no logging plugin, since requests carry secrets.
 */
internal fun createHttpClient(engine: HttpClientEngine, tokenStore: TokenStore): HttpClient =
    HttpClient(engine) {
        install(ContentNegotiation) { json(ApiClient.JSON_DEFAULT) }
        install(bearerTokenPlugin(tokenStore))
    }

package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.data.api.infrastructure.ApiClient
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * The one HTTP client shared by the generated APIs: JSON with the generated client's settings and
 * the bearer token from [tokenStore]. Deliberately no logging plugin, since requests carry secrets.
 */
internal fun createHttpClient(engine: HttpClientEngine, tokenStore: TokenStore): HttpClient =
    HttpClient(engine) {
        install(ContentNegotiation) { json(apiJson) }
        install(bearerTokenPlugin(tokenStore))
        install(HttpTimeout) { connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS }
    }

/**
 * The same client with more time for the server to answer, for an import: it then reads a shop and
 * downloads photos.
 */
internal fun HttpClient.withImportTimeout(): HttpClient = config {
    install(HttpTimeout) { socketTimeoutMillis = IMPORT_TIMEOUT_MILLIS }
}

private const val IMPORT_TIMEOUT_MILLIS = 120_000L

/** Short, because the app goes on without the server when it cannot be reached. */
private const val CONNECT_TIMEOUT_MILLIS = 5_000L

/** Also reads an optional enum with a value this version does not know as absent. */
private val apiJson = Json(ApiClient.JSON_DEFAULT) { coerceInputValues = true }

package com.spiderbiggen.tazza.data.network

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.timeout
import io.ktor.http.encodedPath

private const val IMPORT_TIMEOUT_MILLIS = 120_000L

/**
 * Gives the server more time for an import, during which it reads a shop and downloads photos. It
 * needs the `HttpTimeout` plugin. Other requests keep the limits of the engine.
 */
internal val importTimeoutPlugin =
    createClientPlugin("TazzaImportTimeout") {
        onRequest { request, _ ->
            if ("/api/v1/imports/" in request.url.encodedPath) {
                request.timeout { socketTimeoutMillis = IMPORT_TIMEOUT_MILLIS }
            }
        }
    }

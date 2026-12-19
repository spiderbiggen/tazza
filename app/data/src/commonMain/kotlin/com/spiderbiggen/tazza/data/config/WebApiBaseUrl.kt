package com.spiderbiggen.tazza.data.config

import io.ktor.http.decodeURLQueryComponent

private val LOCAL_HOSTS = setOf("localhost", "127.0.0.1", "[::1]")

/** Where the API listens on a developer machine by default. */
internal const val LOCAL_API_BASE_URL = "http://localhost:8080"

private const val OVERRIDE_PARAMETER = "api"

/**
 * Picks the API base URL for a page of the Wasm admin view.
 *
 * On a deployed page the API is served from the same [origin]. On a local page ([hostname] is
 * localhost) the API normally runs on another port, so the default is [LOCAL_API_BASE_URL] and the
 * `?api=<url>` parameter in [search] can point somewhere else. The parameter is ignored anywhere
 * else: a crafted link must not be able to send the user's password to another server.
 */
fun resolveWebApiBaseUrl(origin: String, hostname: String, search: String): String {
    if (hostname !in LOCAL_HOSTS) return origin.trimEnd('/')
    val override = queryParameter(search, OVERRIDE_PARAMETER)?.trimEnd('/')
    val valid =
        override != null && (override.startsWith("http://") || override.startsWith("https://"))
    return if (valid) override else LOCAL_API_BASE_URL
}

private fun queryParameter(search: String, name: String): String? =
    search
        .removePrefix("?")
        .split('&')
        .map { it.substringBefore('=') to it.substringAfter('=', "") }
        .firstOrNull { (key, _) -> key == name }
        ?.second
        ?.decodeURLQueryComponent()
        ?.takeIf { it.isNotBlank() }

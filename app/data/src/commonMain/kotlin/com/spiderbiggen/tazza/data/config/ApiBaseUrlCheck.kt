package com.spiderbiggen.tazza.data.config

/**
 * Fails fast when an entry point has no usable API base URL. Release builds get it from the
 * `tazza.apiBaseUrl` Gradle property (or the `TAZZA_API_BASE_URL` environment variable) and must
 * use https, because the password and the token travel to it; [allowHttp] is for debug builds.
 */
fun checkApiBaseUrl(url: String, allowHttp: Boolean) {
    check(url.isNotBlank()) {
        "No API base URL: build with -Ptazza.apiBaseUrl=https://... or set TAZZA_API_BASE_URL"
    }
    check(allowHttp || url.startsWith("https://")) { "The API base URL must use https" }
}

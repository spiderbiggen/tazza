package com.spiderbiggen.tazza.data.config

import kotlin.test.Test
import kotlin.test.assertEquals

class WebApiBaseUrlTest {
    @Test
    fun `given a deployed page when resolving then the API is on the same origin`() {
        assertEquals(
            "https://tazza.example",
            resolveWebApiBaseUrl("https://tazza.example", "tazza.example", ""),
        )
    }

    @Test
    fun `given a deployed page with an api parameter when resolving then the parameter is ignored`() {
        assertEquals(
            "https://tazza.example",
            resolveWebApiBaseUrl(
                "https://tazza.example",
                "tazza.example",
                "?api=https://evil.example",
            ),
        )
    }

    @Test
    fun `given a local page without a parameter when resolving then the local default is used`() {
        assertEquals(
            LOCAL_API_BASE_URL,
            resolveWebApiBaseUrl("http://localhost:8081", "localhost", ""),
        )
    }

    @Test
    fun `given a local page with an api parameter when resolving then it is used without a trailing slash`() {
        assertEquals(
            "http://192.168.1.5:8080",
            resolveWebApiBaseUrl(
                "http://localhost:8081",
                "localhost",
                "?x=1&api=http%3A%2F%2F192.168.1.5%3A8080%2F",
            ),
        )
    }

    @Test
    fun `given a local page with a parameter that is not an http url when resolving then the default is used`() {
        for (value in listOf("javascript:alert(1)", "", "ftp://host")) {
            assertEquals(
                LOCAL_API_BASE_URL,
                resolveWebApiBaseUrl("http://127.0.0.1:8081", "127.0.0.1", "?api=$value"),
            )
        }
    }
}

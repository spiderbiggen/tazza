package com.spiderbiggen.tazza.admin

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import com.spiderbiggen.tazza.presentation.App
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js
import org.koin.core.context.startKoin
import org.koin.dsl.module

/** The API listens on :8080 by default; the admin view is served from the same machine. */
private const val API_BASE_URL = "http://localhost:8080"

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    startKoin {
        modules(
            module {
                single<HttpClientEngine> { Js.create() }
                // In memory on purpose: browser storage is readable by any script on the page.
                single<TokenStore> { InMemoryTokenStore() }
            },
            dataModule(API_BASE_URL),
        )
    }
    ComposeViewport { App() }
}

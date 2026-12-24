package com.spiderbiggen.tazza.admin

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.spiderbiggen.tazza.data.config.resolveWebApiBaseUrl
import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import com.spiderbiggen.tazza.presentation.DeviceName
import com.spiderbiggen.tazza.presentation.admin.AdminApp
import com.spiderbiggen.tazza.presentation.presentationModule
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js
import kotlinx.browser.window
import org.koin.core.context.startKoin
import org.koin.dsl.module

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    startKoin {
        modules(
            module {
                single<HttpClientEngine> { Js.create() }
                // In memory on purpose: browser storage is readable by any script on the page.
                single<TokenStore> { InMemoryTokenStore() }
                single { DeviceName("Admin view") }
            },
            dataModule(
                resolveWebApiBaseUrl(
                    origin = window.location.origin,
                    hostname = window.location.hostname,
                    search = window.location.search,
                )
            ),
            presentationModule,
        )
    }
    ComposeViewport { AdminApp() }
}

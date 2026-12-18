package com.spiderbiggen.tazza.android

import android.app.Application
import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.context.startKoin
import org.koin.dsl.module

/** Starts Koin with the data layer on the OkHttp Ktor engine. */
class TazzaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            modules(
                module {
                    single<HttpClientEngine> { OkHttp.create() }
                    // In memory until the encrypted store replaces it.
                    single<TokenStore> { InMemoryTokenStore() }
                },
                dataModule(BuildConfig.API_BASE_URL),
            )
        }
    }
}

package com.spiderbiggen.tazza.android

import android.app.Application
import com.spiderbiggen.tazza.data.dataModule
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
                module { single<HttpClientEngine> { OkHttp.create() } },
                dataModule(API_BASE_URL),
            )
        }
    }

    private companion object {
        /** The emulator's alias for the host machine; the API listens on :8080 by default. */
        const val API_BASE_URL = "http://10.0.2.2:8080"
    }
}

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
                dataModule(BuildConfig.API_BASE_URL),
            )
        }
    }
}

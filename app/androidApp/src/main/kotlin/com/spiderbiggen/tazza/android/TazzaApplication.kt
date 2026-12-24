package com.spiderbiggen.tazza.android

import android.app.Application
import android.os.Build
import com.spiderbiggen.tazza.data.config.checkApiBaseUrl
import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.PhotoFiles
import com.spiderbiggen.tazza.data.offline.SendLater
import com.spiderbiggen.tazza.data.offline.WorkManagerSendLater
import com.spiderbiggen.tazza.data.offlineModule
import com.spiderbiggen.tazza.data.storage.DirectoryPhotoFiles
import com.spiderbiggen.tazza.data.storage.RoomLocalStore
import com.spiderbiggen.tazza.data.storage.createAndroidTokenStore
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import com.spiderbiggen.tazza.presentation.DeviceName
import com.spiderbiggen.tazza.presentation.presentationModule
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.context.startKoin
import org.koin.dsl.module

/** Starts Koin with the screens and the data layer on the OkHttp Ktor engine. */
class TazzaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        checkApiBaseUrl(BuildConfig.API_BASE_URL, allowHttp = BuildConfig.DEBUG)
        startKoin {
            modules(
                module {
                    single<HttpClientEngine> { OkHttp.create() }
                    // Encrypted with a key held by the Android Keystore.
                    single<TokenStore> { createAndroidTokenStore(this@TazzaApplication) }
                    single { DeviceName(Build.MODEL) }
                    single<LocalStore> { RoomLocalStore(this@TazzaApplication) }
                    single<PhotoFiles> { DirectoryPhotoFiles(this@TazzaApplication) }
                    single<SendLater> { WorkManagerSendLater(this@TazzaApplication) }
                },
                dataModule(BuildConfig.API_BASE_URL),
                offlineModule(BuildConfig.API_BASE_URL),
                presentationModule,
            )
        }
    }
}

package com.spiderbiggen.tazza.data

import coil3.ComponentRegistry
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.api.client.SyncApi
import com.spiderbiggen.tazza.data.network.photoComponents
import com.spiderbiggen.tazza.data.offline.EditSender
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.OfflineAuthRepository
import com.spiderbiggen.tazza.data.offline.OfflineImageRepository
import com.spiderbiggen.tazza.data.offline.OfflineRefresher
import com.spiderbiggen.tazza.data.offline.OfflineRows
import com.spiderbiggen.tazza.data.offline.PhotoFiles
import com.spiderbiggen.tazza.data.offline.SendLater
import com.spiderbiggen.tazza.data.offline.StoreOwner
import com.spiderbiggen.tazza.data.offline.StoredRows
import com.spiderbiggen.tazza.data.offline.SyncClient
import com.spiderbiggen.tazza.data.offline.SynchronizedEdits
import com.spiderbiggen.tazza.data.offline.Synchronizer
import com.spiderbiggen.tazza.data.offline.WaitingPhotos
import com.spiderbiggen.tazza.data.repositories.ApiAuthRepository
import com.spiderbiggen.tazza.data.repositories.ApiImageRepository
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import io.ktor.client.HttpClient
import org.koin.dsl.module

/**
 * Koin module that keeps the rows for [dataModule], which has the same [baseUrl], on the device, so
 * the app works without the server. The caller must also provide a [LocalStore], [PhotoFiles],
 * [SendLater] and a `TokenStore` backed by secure storage.
 */
fun offlineModule(baseUrl: String) = module {
    single { RecipesApi(baseUrl, get<HttpClient>()) }
    single { SyncApi(baseUrl, get<HttpClient>()) }
    single { StoreOwner(get(), get(), get()) }
    single { WaitingPhotos(get(), get(), ApiImageRepository(get())) }
    single { SyncClient(get(), EditSender(get()), get()) }
    single { Synchronizer(get(), get(), get(), get()) }
    single { StoredRows(get(), get(), get()) }
    single { OfflineRows(get(), get(), get()) }
    single<RowSource> { get<OfflineRows>() }
    single<Refresher> { OfflineRefresher(get(), get(), get(), get()) }
    single<OfflineEditsRepository> { SynchronizedEdits(get()) }
    single<ImageRepository> { OfflineImageRepository(ApiImageRepository(get()), get(), get()) }
    single<ComponentRegistry> { photoComponents(baseUrl, get(), get<PhotoFiles>()) }
    single<AuthRepository> { OfflineAuthRepository(ApiAuthRepository(get(), get()), get(), get()) }
}

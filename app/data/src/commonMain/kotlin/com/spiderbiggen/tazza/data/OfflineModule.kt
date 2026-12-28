package com.spiderbiggen.tazza.data

import coil3.ComponentRegistry
import com.spiderbiggen.tazza.data.api.client.SyncApi
import com.spiderbiggen.tazza.data.network.photoComponents
import com.spiderbiggen.tazza.data.offline.EditSender
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.OfflineAuthRepository
import com.spiderbiggen.tazza.data.offline.OfflineBagRepository
import com.spiderbiggen.tazza.data.offline.OfflineBeanRepository
import com.spiderbiggen.tazza.data.offline.OfflineBrewRepository
import com.spiderbiggen.tazza.data.offline.OfflineBrewerRepository
import com.spiderbiggen.tazza.data.offline.OfflineFlavorTagRepository
import com.spiderbiggen.tazza.data.offline.OfflineGrinderRepository
import com.spiderbiggen.tazza.data.offline.OfflineImageRepository
import com.spiderbiggen.tazza.data.offline.OfflineMethodRepository
import com.spiderbiggen.tazza.data.offline.OfflineModelRepository
import com.spiderbiggen.tazza.data.offline.OfflineOriginRepository
import com.spiderbiggen.tazza.data.offline.OfflineRecipeRepository
import com.spiderbiggen.tazza.data.offline.OfflineRefresher
import com.spiderbiggen.tazza.data.offline.OfflineRoasterRepository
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
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.HttpClient
import org.koin.dsl.module

/**
 * Koin module that makes the repositories of [dataModule], which must be loaded before it with the
 * same [baseUrl], work without the server. The caller must also provide a [LocalStore],
 * [PhotoFiles] and [SendLater].
 */
fun offlineModule(baseUrl: String) = module {
    single { SyncApi(baseUrl, get<HttpClient>()) }
    single { StoreOwner(get(), get(), get()) }
    single { WaitingPhotos(get(), get(), ApiImageRepository(get())) }
    single { SyncClient(get(), EditSender(baseUrl, get()), get()) }
    single { Synchronizer(get(), get(), get(), get()) }
    single { StoredRows(get(), get(), get()) }
    single { OfflineRows(get(), get(), get()) }
    single<Refresher> { OfflineRefresher(get(), get(), get(), get()) }
    single<OfflineEditsRepository> { SynchronizedEdits(get()) }
    single<ImageRepository> { OfflineImageRepository(ApiImageRepository(get()), get(), get()) }
    single<ComponentRegistry> { photoComponents(baseUrl, get(), get<PhotoFiles>()) }
    single<AuthRepository> { OfflineAuthRepository(ApiAuthRepository(get(), get()), get(), get()) }
    single<BagRepository> { OfflineBagRepository(get()) }
    single<BrewRepository> { OfflineBrewRepository(get()) }
    single<GrinderRepository> { OfflineGrinderRepository(get()) }
    single<BrewerRepository> { OfflineBrewerRepository(get()) }
    single<MethodRepository> { OfflineMethodRepository(get()) }
    single<RecipeRepository> { OfflineRecipeRepository(get()) }
    single<BeanRepository> { OfflineBeanRepository(get()) }
    single<RoasterRepository> { OfflineRoasterRepository(get()) }
    single<ModelRepository> { OfflineModelRepository(get()) }
    single<FlavorTagRepository> { OfflineFlavorTagRepository(get()) }
    single<OriginRepository> { OfflineOriginRepository(get()) }
}

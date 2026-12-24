package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.api.client.SyncApi
import com.spiderbiggen.tazza.data.offline.EditSender
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.OfflineAuthRepository
import com.spiderbiggen.tazza.data.offline.OfflineBagRepository
import com.spiderbiggen.tazza.data.offline.OfflineBeanRepository
import com.spiderbiggen.tazza.data.offline.OfflineBrewRepository
import com.spiderbiggen.tazza.data.offline.OfflineBrewerRepository
import com.spiderbiggen.tazza.data.offline.OfflineFlavorTagRepository
import com.spiderbiggen.tazza.data.offline.OfflineGrinderRepository
import com.spiderbiggen.tazza.data.offline.OfflineMethodRepository
import com.spiderbiggen.tazza.data.offline.OfflineModelRepository
import com.spiderbiggen.tazza.data.offline.OfflineOriginRepository
import com.spiderbiggen.tazza.data.offline.OfflineRecipeRepository
import com.spiderbiggen.tazza.data.offline.OfflineRoasterRepository
import com.spiderbiggen.tazza.data.offline.OfflineRows
import com.spiderbiggen.tazza.data.offline.SyncClient
import com.spiderbiggen.tazza.data.offline.Synchronizer
import com.spiderbiggen.tazza.data.repositories.ApiAuthRepository
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.HttpClient
import org.koin.dsl.module

/**
 * Koin module that makes the repositories of [dataModule], which must be loaded before it with the
 * same [baseUrl], work without the server. The caller must also provide a [LocalStore].
 */
fun offlineModule(baseUrl: String) = module {
    single { SyncApi(baseUrl, get<HttpClient>()) }
    single { SyncClient(get(), get(), EditSender(baseUrl, get())) }
    single { Synchronizer(get(), get(), get()) }
    single { OfflineRows(get(), get()) }
    single<AuthRepository> { OfflineAuthRepository(ApiAuthRepository(get(), get()), get()) }
    single<BagRepository> { OfflineBagRepository(get()) }
    single<BrewRepository> { OfflineBrewRepository(get()) }
    single<GrinderRepository> { OfflineGrinderRepository(get(), get()) }
    single<BrewerRepository> { OfflineBrewerRepository(get(), get()) }
    single<MethodRepository> { OfflineMethodRepository(get(), get()) }
    single<RecipeRepository> { OfflineRecipeRepository(get(), get()) }
    single<BeanRepository> { OfflineBeanRepository(get(), get(), get()) }
    single<RoasterRepository> { OfflineRoasterRepository(get(), get(), get()) }
    single<ModelRepository> { OfflineModelRepository(get(), get()) }
    single<FlavorTagRepository> { OfflineFlavorTagRepository(get(), get()) }
    single<OriginRepository> { OfflineOriginRepository(get(), get()) }
}

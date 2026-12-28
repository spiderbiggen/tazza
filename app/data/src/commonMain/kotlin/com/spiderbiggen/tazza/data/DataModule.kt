package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.ImagesApi
import com.spiderbiggen.tazza.data.api.client.ImportsApi
import com.spiderbiggen.tazza.data.network.createHttpClient
import com.spiderbiggen.tazza.data.network.withImportTimeout
import com.spiderbiggen.tazza.data.repositories.ApiExportRepository
import com.spiderbiggen.tazza.data.repositories.ApiShopImportRepository
import com.spiderbiggen.tazza.data.repositories.StoredBagRepository
import com.spiderbiggen.tazza.data.repositories.StoredBeanRepository
import com.spiderbiggen.tazza.data.repositories.StoredBrewRepository
import com.spiderbiggen.tazza.data.repositories.StoredBrewerRepository
import com.spiderbiggen.tazza.data.repositories.StoredFlavorTagRepository
import com.spiderbiggen.tazza.data.repositories.StoredGrinderRepository
import com.spiderbiggen.tazza.data.repositories.StoredMethodRepository
import com.spiderbiggen.tazza.data.repositories.StoredModelRepository
import com.spiderbiggen.tazza.data.repositories.StoredOriginRepository
import com.spiderbiggen.tazza.data.repositories.StoredRecipeRepository
import com.spiderbiggen.tazza.data.repositories.StoredRoasterRepository
import com.spiderbiggen.tazza.data.rows.RowSender
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.ExportRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.dsl.module

/**
 * Koin module that binds the `:domain` repository interfaces to rows of the API at [baseUrl].
 *
 * The caller must also provide a [HttpClientEngine] (OkHttp on Android, Js on Wasm), and load one
 * of the modules that say where the rows are: [offlineModule] on Android or [browserModule] in a
 * browser.
 */
fun dataModule(baseUrl: String) = module {
    single<HttpClient> { createHttpClient(get(), get()) }
    single { CatalogApi(baseUrl, get<HttpClient>()) }
    single { AuthApi(baseUrl, get<HttpClient>()) }
    single { ImagesApi(baseUrl, get<HttpClient>()) }
    single { ImportsApi(baseUrl, get<HttpClient>().withImportTimeout()) }
    single { RowSender(baseUrl, get()) }
    single<RoasterRepository> { StoredRoasterRepository(get()) }
    single<BeanRepository> { StoredBeanRepository(get()) }
    single<ModelRepository> { StoredModelRepository(get()) }
    single<FlavorTagRepository> { StoredFlavorTagRepository(get()) }
    single<OriginRepository> { StoredOriginRepository(get()) }
    single<MethodRepository> { StoredMethodRepository(get()) }
    single<RecipeRepository> { StoredRecipeRepository(get()) }
    single<GrinderRepository> { StoredGrinderRepository(get()) }
    single<BrewerRepository> { StoredBrewerRepository(get()) }
    single<ShopImportRepository> { ApiShopImportRepository(get(), get()) }
    single<BagRepository> { StoredBagRepository(get()) }
    single<BrewRepository> { StoredBrewRepository(get()) }
    single<ExportRepository> { ApiExportRepository(baseUrl, get()) }
}

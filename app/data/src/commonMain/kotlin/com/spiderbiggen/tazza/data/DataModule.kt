package com.spiderbiggen.tazza.data

import coil3.ComponentRegistry
import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.client.BagsApi
import com.spiderbiggen.tazza.data.api.client.BrewsApi
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.GearApi
import com.spiderbiggen.tazza.data.api.client.ImagesApi
import com.spiderbiggen.tazza.data.api.client.ImportsApi
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.network.createHttpClient
import com.spiderbiggen.tazza.data.network.photoComponents
import com.spiderbiggen.tazza.data.network.withImportTimeout
import com.spiderbiggen.tazza.data.repositories.ApiAuthRepository
import com.spiderbiggen.tazza.data.repositories.ApiBagRepository
import com.spiderbiggen.tazza.data.repositories.ApiBeanRepository
import com.spiderbiggen.tazza.data.repositories.ApiBrewRepository
import com.spiderbiggen.tazza.data.repositories.ApiBrewerRepository
import com.spiderbiggen.tazza.data.repositories.ApiExportRepository
import com.spiderbiggen.tazza.data.repositories.ApiFlavorTagRepository
import com.spiderbiggen.tazza.data.repositories.ApiGrinderRepository
import com.spiderbiggen.tazza.data.repositories.ApiImageRepository
import com.spiderbiggen.tazza.data.repositories.ApiMethodRepository
import com.spiderbiggen.tazza.data.repositories.ApiModelRepository
import com.spiderbiggen.tazza.data.repositories.ApiOriginRepository
import com.spiderbiggen.tazza.data.repositories.ApiRecipeRepository
import com.spiderbiggen.tazza.data.repositories.ApiRoasterRepository
import com.spiderbiggen.tazza.data.repositories.ApiShopImportRepository
import com.spiderbiggen.tazza.data.repositories.DataApis
import com.spiderbiggen.tazza.data.repositories.RememberedData
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.ExportRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.NoOfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.dsl.module

/**
 * Koin module that binds the `:domain` repository interfaces to the API at [baseUrl].
 *
 * The caller must also provide two platform specific bindings: a [HttpClientEngine] (OkHttp on
 * Android, Js on Wasm) and a `TokenStore` backed by secure storage. A page in a browser loads
 * [browserModule] for the latter.
 */
fun dataModule(baseUrl: String) = module {
    single<HttpClient> { createHttpClient(get(), get()) }
    single { CatalogApi(baseUrl, get<HttpClient>()) }
    single { AuthApi(baseUrl, get<HttpClient>()) }
    single { GearApi(baseUrl, get<HttpClient>()) }
    single { BagsApi(baseUrl, get<HttpClient>()) }
    single { BrewsApi(baseUrl, get<HttpClient>()) }
    single { RecipesApi(baseUrl, get<HttpClient>()) }
    single { ImagesApi(baseUrl, get<HttpClient>()) }
    single { ImportsApi(baseUrl, get<HttpClient>().withImportTimeout()) }
    // For the image loader that `:presentation` makes.
    single<ComponentRegistry> { photoComponents(baseUrl, get()) }
    single { DataApis(get(), get(), get(), get(), get()) }
    single { RememberedData(get()) }
    single<Refresher> { get<RememberedData>() }
    single<OfflineEditsRepository> { NoOfflineEdits }
    single<RoasterRepository> { ApiRoasterRepository(get(), get()) }
    single<BeanRepository> { ApiBeanRepository(get(), get()) }
    single<ModelRepository> { ApiModelRepository(get(), get()) }
    single<FlavorTagRepository> { ApiFlavorTagRepository(get()) }
    single<OriginRepository> { ApiOriginRepository(get()) }
    single<MethodRepository> { ApiMethodRepository(get(), get()) }
    single<RecipeRepository> { ApiRecipeRepository(get(), get()) }
    single<GrinderRepository> { ApiGrinderRepository(get(), get()) }
    single<BrewerRepository> { ApiBrewerRepository(get(), get()) }
    single<ImageRepository> { ApiImageRepository(get()) }
    single<ShopImportRepository> { ApiShopImportRepository(get(), get()) }
    single<BagRepository> { ApiBagRepository(get(), get()) }
    single<BrewRepository> { ApiBrewRepository(get(), get()) }
    single<ExportRepository> { ApiExportRepository(baseUrl, get()) }
    single<AuthRepository> { ApiAuthRepository(get(), get()) }
}

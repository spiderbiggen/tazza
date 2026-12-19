package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.network.createHttpClient
import com.spiderbiggen.tazza.data.repositories.ApiAuthRepository
import com.spiderbiggen.tazza.data.repositories.ApiBeanRepository
import com.spiderbiggen.tazza.data.repositories.ApiFlavorTagRepository
import com.spiderbiggen.tazza.data.repositories.ApiRoasterRepository
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.dsl.module

/**
 * Koin module that binds the `:domain` repository interfaces to the API at [baseUrl].
 *
 * The caller must also provide two platform specific bindings: a [HttpClientEngine] (OkHttp on
 * Android, Js on Wasm) and a `TokenStore` backed by secure storage.
 */
fun dataModule(baseUrl: String) = module {
    single<HttpClient> { createHttpClient(get(), get()) }
    single { CatalogApi(baseUrl, get<HttpClient>()) }
    single { AuthApi(baseUrl, get<HttpClient>()) }
    single<RoasterRepository> { ApiRoasterRepository(get()) }
    single<BeanRepository> { ApiBeanRepository(get()) }
    single<FlavorTagRepository> { ApiFlavorTagRepository(get()) }
    single<AuthRepository> { ApiAuthRepository(get(), get()) }
}

package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.repositories.ApiBeanRepository
import com.spiderbiggen.tazza.data.repositories.ApiFlavorTagRepository
import com.spiderbiggen.tazza.data.repositories.ApiRoasterRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.engine.HttpClientEngine
import org.koin.dsl.module

/**
 * Koin module that binds the `:domain` repository interfaces to the API at [baseUrl].
 *
 * The caller must also provide a [HttpClientEngine] binding, because the engine is platform
 * specific (OkHttp on Android, Js on Wasm).
 */
fun dataModule(baseUrl: String) = module {
    single { CatalogApi(baseUrl, get<HttpClientEngine>()) }
    single<RoasterRepository> { ApiRoasterRepository(get()) }
    single<BeanRepository> { ApiBeanRepository(get()) }
    single<FlavorTagRepository> { ApiFlavorTagRepository(get()) }
}

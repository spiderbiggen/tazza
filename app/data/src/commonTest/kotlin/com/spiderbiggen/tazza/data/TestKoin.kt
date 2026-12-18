package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/** The bindings an entry point supplies to [dataModule]: a Ktor engine and a token store. */
internal fun platformModule(
    engine: HttpClientEngine,
    tokenStore: TokenStore = InMemoryTokenStore(),
): Module = module {
    single<HttpClientEngine> { engine }
    single<TokenStore> { tokenStore }
}

internal fun testKoin(
    engine: HttpClientEngine,
    tokenStore: TokenStore = InMemoryTokenStore(),
): Koin = koinApplication {
    modules(platformModule(engine, tokenStore), dataModule("http://api.test"))
}
    .koin

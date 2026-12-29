package com.spiderbiggen.tazza.data

import coil3.ComponentRegistry
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.data.network.photoComponents
import com.spiderbiggen.tazza.data.repositories.ApiImageRepository
import com.spiderbiggen.tazza.data.repositories.BrowserAuthRepository
import com.spiderbiggen.tazza.data.rows.CatalogMemory
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.NoOfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import org.koin.dsl.module

/**
 * Koin module that keeps the catalog for [dataModule], which has the same [baseUrl], for as long as
 * the page is open. There is nothing of the user in it. The login is a cookie instead of a token,
 * so the page has to be on the origin of the API.
 */
fun browserModule(baseUrl: String) = module {
    // Stays empty, so requests have no `Authorization` header and the server reads the cookie.
    single<TokenStore> { InMemoryTokenStore() }
    single { CatalogMemory(get(), get()) }
    single<RowSource> { get<CatalogMemory>() }
    single<Refresher> { get<CatalogMemory>() }
    single<OfflineEditsRepository> { NoOfflineEdits }
    single<ImageRepository> { ApiImageRepository(get()) }
    // For the image loader that `:presentation` makes.
    single<ComponentRegistry> { photoComponents(baseUrl, get()) }
    single<AuthRepository> { BrowserAuthRepository(get(), get()) }
}

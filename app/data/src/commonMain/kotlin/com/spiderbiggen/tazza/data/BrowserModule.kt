package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.data.repositories.BrowserAuthRepository
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import org.koin.dsl.module

/**
 * For a page in a browser, loaded after [dataModule]: the login is a cookie instead of a token. The
 * page has to be on the origin of the API.
 */
fun browserModule() = module {
    // Stays empty, so requests have no `Authorization` header and the server reads the cookie.
    single<TokenStore> { InMemoryTokenStore() }
    single<AuthRepository> { BrowserAuthRepository(get(), get()) }
}

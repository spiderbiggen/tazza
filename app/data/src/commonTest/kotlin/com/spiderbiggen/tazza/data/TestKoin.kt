package com.spiderbiggen.tazza.data

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

/** An app in a browser, in which [changes] replaces bindings. */
internal fun testKoin(engine: HttpClientEngine, changes: Module = module {}): Koin =
    koinApplication {
        modules(
            platformModule(engine),
            dataModule("http://api.test"),
            browserModule("http://api.test"),
            changes,
        )
    }
    .koin

/** What [rows] has after [part] was refreshed, or why the server did not give it. */
internal suspend fun <T> Koin.load(
    part: DataPart,
    rows: Koin.() -> Flow<Stored<T>>,
): Either<DomainError, T> {
    val error = get<Refresher>().refresh(setOf(part))[part]
    return error?.left() ?: rows().first().value.right()
}

/** What [rows] has after [part] was refreshed, also when the server did not give it. */
internal suspend fun <T> Koin.read(part: DataPart, rows: Koin.() -> Flow<Stored<T>>): T {
    get<Refresher>().refresh(setOf(part))
    return rows().first().value
}

/** The bean with this [id] after it alone was refreshed, or why the server did not give it. */
internal suspend fun Koin.one(id: BeanId): Either<DomainError, Bean> =
    get<Refresher>().refreshBean(id).map {
        get<BeanRepository>().beans().first().value.first { it.id == id }
    }

/** The roaster with this [id] after it alone was refreshed. */
internal suspend fun Koin.one(id: RoasterId): Either<DomainError, Roaster> =
    get<Refresher>().refreshRoaster(id).map {
        get<RoasterRepository>().roasters().first().value.first { it.id == id }
    }

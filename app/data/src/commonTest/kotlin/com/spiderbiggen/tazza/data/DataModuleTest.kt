package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.data.offline.InMemoryLocalStore
import com.spiderbiggen.tazza.data.offline.InMemoryPhotoFiles
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.PhotoFiles
import com.spiderbiggen.tazza.data.offline.SendLater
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
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Clock
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.check.checkModules

private const val URL = "http://api.test"

class DataModuleTest {
    private val engineModule = platformModule(MockEngine { respondOk() })
    private val device = module {
        single<LocalStore> { InMemoryLocalStore() }
        single<PhotoFiles> { InMemoryPhotoFiles { Clock.System.now() } }
        single<SendLater> { SendLater {} }
    }

    private fun assertComplete(vararg modules: Module) {
        val all = listOf(engineModule, dataModule(URL)) + modules
        koinApplication {
            modules(all)
            checkModules()
        }
            .close()
        val koin = koinApplication { modules(all) }.koin
        listOf(
                AuthRepository::class,
                BagRepository::class,
                BeanRepository::class,
                BrewRepository::class,
                BrewerRepository::class,
                ExportRepository::class,
                FlavorTagRepository::class,
                GrinderRepository::class,
                ImageRepository::class,
                MethodRepository::class,
                ModelRepository::class,
                OfflineEditsRepository::class,
                OriginRepository::class,
                RecipeRepository::class,
                Refresher::class,
                RoasterRepository::class,
                ShopImportRepository::class,
            )
            .forEach { assertNotNull(koin.getOrNull<Any>(it), "$it") }
    }

    @Test
    fun `given the modules for a browser when checked then every repository is bound`() =
        assertComplete(browserModule(URL))

    @Test
    fun `given the modules for Android when checked then every repository is bound`() =
        assertComplete(offlineModule(URL), device)
}

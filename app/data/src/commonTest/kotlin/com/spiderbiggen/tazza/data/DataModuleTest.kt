package com.spiderbiggen.tazza.data

import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlin.test.Test
import kotlin.test.assertNotNull
import org.koin.dsl.koinApplication
import org.koin.test.check.checkModules

class DataModuleTest {
    private val engineModule = platformModule(MockEngine { respondOk() })

    @Test
    fun `given an engine binding when the modules are checked then every definition resolves`() {
        koinApplication {
            modules(engineModule, dataModule("http://api.test"))
            checkModules()
        }
            .close()
    }

    @Test
    fun `given dataModule when started then the domain repositories are bound`() {
        val koin = koinApplication { modules(engineModule, dataModule("http://api.test")) }.koin

        assertNotNull(koin.getOrNull<RoasterRepository>())
        assertNotNull(koin.getOrNull<BeanRepository>())
        assertNotNull(koin.getOrNull<FlavorTagRepository>())
        assertNotNull(koin.getOrNull<AuthRepository>())
    }
}

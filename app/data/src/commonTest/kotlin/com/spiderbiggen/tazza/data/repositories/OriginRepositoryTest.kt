package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class OriginRepositoryTest {
    @Test
    fun `given origins when loaded then a country has no region`() = runTest {
        val paths = mutableListOf<String>()
        val body = """[{"country":"Kenya"},{"country":"Kenya","region":"Nyeri"}]"""
        val engine = MockEngine { request ->
            paths += request.url.encodedPath
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val origins = testKoin(engine).load(DataPart.Origins) { get<OriginRepository>().origins() }

        assertEquals(listOf(Origin("Kenya", null), Origin("Kenya", "Nyeri")), origins.getOrNull())
        assertEquals(listOf("/api/v1/origins"), paths)
    }
}

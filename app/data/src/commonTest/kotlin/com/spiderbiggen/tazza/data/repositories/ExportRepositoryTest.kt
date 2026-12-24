package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.domain.repositories.ExportRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.writeFully
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

class ExportRepositoryTest {
    private val written = mutableListOf<ByteArray>()

    private fun repository(engine: MockEngine) = testKoin(engine).get<ExportRepository>()

    @Test
    fun `given each kind when exported then its own file is read`() = runTest {
        val paths = mutableListOf<String>()
        val repository =
            repository(
                MockEngine {
                    paths += it.url.encodedPath
                    respond("")
                }
            )

        ExportKind.entries.forEach { repository.export(it) {} }

        assertEquals(
            listOf("/api/v1/export", "/api/v1/export/brews.csv", "/api/v1/export/images.zip"),
            paths,
        )
    }

    @Test
    fun `given a large file when exported then it is passed on whole and in parts`() = runTest {
        val file = ByteArray(200_000) { it.toByte() }
        val repository = repository(MockEngine { respond(file) })

        val result = repository.export(ExportKind.Photos) { written += it }

        assertEquals(Unit.right(), result)
        assertContentEquals(file, written.reduce(ByteArray::plus))
        assertEquals(true, written.size > 1)
    }

    @Test
    fun `given a rejected token when exported then nothing is written`() = runTest {
        val repository = repository(MockEngine { respondError(HttpStatusCode.Unauthorized) })

        val result = repository.export(ExportKind.Brews) { written += it }

        assertEquals(DomainError.Unauthorized.left(), result)
        assertEquals(0, written.size)
    }

    @Test
    fun `given a connection that breaks halfway when exported then it is an error`() = runTest {
        val body = ByteChannel()
        val repository = repository(MockEngine { respond(body) })
        launch {
            body.writeFully(ByteArray(10))
            body.flush()
            body.cancel(IOException("reset"))
        }

        val result = repository.export(ExportKind.Photos) { written += it }

        assertIs<DomainError.Unavailable>(result.leftOrNull())
    }
}

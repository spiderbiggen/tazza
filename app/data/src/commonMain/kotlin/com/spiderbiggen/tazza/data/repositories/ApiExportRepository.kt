package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.network.catchFailures
import com.spiderbiggen.tazza.data.network.toError
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.domain.repositories.ExportRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable

/**
 * Reads from the API at [baseUrl] itself, because the generated client keeps a whole file in
 * memory.
 */
internal class ApiExportRepository(
    private val baseUrl: String,
    private val client: HttpClient,
) : ExportRepository {
    override suspend fun export(
        kind: ExportKind,
        write: suspend (ByteArray) -> Unit,
    ): Either<DomainError, Unit> = catchFailures {
        client.prepareGet("${baseUrl.trimEnd('/')}/api/v1/export${kind.path}").execute { response ->
            if (response.status.isSuccess()) response.passOn(write).right()
            else response.status.value.toError().left()
        }
    }
}

private val ExportKind.path: String
    get() =
        when (this) {
            ExportKind.Everything -> ""
            ExportKind.Brews -> "/brews.csv"
            ExportKind.Photos -> "/images.zip"
        }

private suspend fun HttpResponse.passOn(write: suspend (ByteArray) -> Unit) {
    val body = bodyAsChannel()
    val buffer = ByteArray(PART_SIZE)
    while (true) {
        val count = body.readAvailable(buffer)
        if (count < 0) break
        if (count > 0) write(buffer.copyOf(count))
    }
    // A connection that breaks looks like the end of the file.
    body.closedCause?.let { throw it }
}

private const val PART_SIZE = 64 * 1024

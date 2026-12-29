package com.spiderbiggen.tazza.data.rows

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.data.api.infrastructure.wrap
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlin.time.Instant
import kotlinx.serialization.json.JsonElement

/** Replaces and deletes rows of any kind at the API at [baseUrl]. */
internal class RowSender(private val baseUrl: String, private val client: HttpClient) {
    /**
     * Replaces the row by this [body] and gives what [read] makes of the answer. For an edit that
     * waited, [editedAt] is when it was made.
     */
    suspend fun <T> put(
        kind: RowKind<*>,
        id: String,
        body: String,
        editedAt: Instant? = null,
        read: (JsonElement) -> T,
    ): Either<DomainError, T> =
        apiCall({ request<JsonElement>(HttpMethod.Put, kind.pathOf(id), body, editedAt) }) {
            read(it)
        }

    suspend fun delete(
        kind: RowKind<*>,
        id: String,
        editedAt: Instant? = null,
    ): Either<DomainError, Unit> =
        apiCall({ request<Unit>(HttpMethod.Delete, kind.pathOf(id), null, editedAt) }) {}

    private suspend inline fun <reified T : Any> request(
        method: HttpMethod,
        path: String,
        body: String?,
        editedAt: Instant?,
    ): HttpResponse<T> =
        client
            .request(baseUrl.trimEnd('/') + path) {
                this.method = method
                editedAt?.let { header("Edited-At", it.toString()) }
                body?.let { setBody(TextContent(it, ContentType.Application.Json)) }
            }
            .wrap()
}

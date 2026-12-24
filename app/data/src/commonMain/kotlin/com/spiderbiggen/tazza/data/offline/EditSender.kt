package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.left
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
import kotlinx.serialization.json.JsonObject

private val WaitingEdit.path: String
    get() = RowKind.writable.getValue(kind).pathOf(rowId)

/** Sends edits to the API at [baseUrl], as they were stored. */
internal class EditSender(private val baseUrl: String, private val client: HttpClient) {
    /** The row as the server has it afterwards, or null when it is deleted. */
    suspend fun send(edit: WaitingEdit): Either<DomainError, JsonObject?> =
        if (edit.body == null) apiCall({ request<Unit>(edit, edit.madeAt) }) { null }
        else apiCall({ request<JsonElement>(edit, edit.madeAt) }) { it.toRow(edit) }

    /**
     * Sends an edit that the user makes right now. The server then does not refuse it because the
     * clock of this device is behind.
     */
    suspend fun sendNow(edit: WaitingEdit): Either<DomainError, JsonObject?> =
        send(edit).let { sent ->
            val isRefused = edit.body != null && sent == DomainError.InUse.left()
            if (isRefused) apiCall({ request<JsonElement>(edit, madeAt = null) }) { it.toRow(edit) }
            else sent
        }

    private suspend inline fun <reified T : Any> request(
        edit: WaitingEdit,
        madeAt: Instant?,
    ): HttpResponse<T> =
        client
            .request(baseUrl.trimEnd('/') + edit.path) {
                method = if (edit.body == null) HttpMethod.Delete else HttpMethod.Put
                madeAt?.let { header("Edited-At", it.toString()) }
                edit.body?.let { setBody(TextContent(it, ContentType.Application.Json)) }
            }
            .wrap()
}

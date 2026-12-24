package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Stores the row as the [server] has it, or as it will be once the [edit] is sent. */
internal suspend fun LocalTransaction.apply(edit: WaitingEdit, server: JsonObject?) {
    if (edit.body == null) removeRow(edit.kind, edit.rowId)
    else putRow(edit.kind, edit.rowId, (server ?: expectedRow(edit, edit.body)).toString())
}

private suspend fun LocalTransaction.expectedRow(edit: WaitingEdit, body: String): JsonObject {
    val now = JsonPrimitive(edit.madeAt.toString())
    val made = buildMap {
        put("created_at", now)
        user()?.let { put("created_by", JsonPrimitive(it.id)) }
    }
    val stored = row(edit.kind, edit.rowId)?.let { rowJson.decodeFromString<JsonObject>(it) }
    val kept = stored.orEmpty().filterKeys { it in made }
    val own = mapOf("id" to JsonPrimitive(edit.rowId), "updated_at" to now)
    return JsonObject(made + kept + rowJson.decodeFromString<JsonObject>(body) + own)
}

/** The server answered a waiting [edit] with [sent]: its row, null when deleted, or an error. */
internal suspend fun LocalTransaction.finish(
    edit: WaitingEdit,
    sent: Either<DomainError, JsonObject?>,
) {
    removeEdit(edit.id)
    val hasLaterEdit = edits().any { it.kind == edit.kind && it.rowId == edit.rowId }
    sent.fold(
        ifLeft = { error ->
            val isDeleted = edit.body == null && error is DomainError.NotFound
            if (!isDeleted) {
                // The device has a row that the server does not, so everything is fetched again.
                set(StoredValue.CURSOR, null)
                countRefused()
            }
        },
        ifRight = { row -> if (row != null && !hasLaterEdit) apply(edit, row) },
    )
}

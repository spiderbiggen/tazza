package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.rows.rowJson
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** Stores the row as the [server] has it, or as it will be once the [edit] is sent. */
internal suspend fun LocalTransaction.apply(edit: WaitingEdit, server: JsonObject?) {
    if (edit.body == null) removeRow(edit.kind, edit.rowId)
    else putRow(edit.kind, edit.rowId, (server ?: expectedRow(edit, edit.body)).toString())
}

private suspend fun LocalTransaction.expectedRow(edit: WaitingEdit, body: String): JsonObject {
    val fields = rowJson.parseToJsonElement(body)
    if (fields is JsonArray) return fields.toRow(edit)
    val now = JsonPrimitive(edit.madeAt.toString())
    val made = buildMap {
        put("created_at", now)
        put("is_builtin", JsonPrimitive(false))
        user()?.let { put("created_by", JsonPrimitive(it.id)) }
    }
    val stored = row(edit.kind, edit.rowId)?.let { rowJson.decodeFromString<JsonObject>(it) }
    val kept = stored.orEmpty().filterKeys { it in made }
    val own = mapOf("id" to JsonPrimitive(edit.rowId), "updated_at" to now)
    return JsonObject(made + kept + fields.jsonObject + own)
}

/**
 * The row that this body of the [edit], or of the answer to it, stands for. That of the references
 * of a grinder is only their list, and a sync has it together with the id of the grinder.
 */
internal fun JsonElement.toRow(edit: WaitingEdit): JsonObject =
    if (this is JsonArray)
        JsonObject(mapOf("user_grinder_id" to JsonPrimitive(edit.rowId), "references" to this))
    else jsonObject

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

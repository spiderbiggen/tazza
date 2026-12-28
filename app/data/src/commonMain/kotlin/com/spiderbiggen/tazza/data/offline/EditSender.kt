package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.left
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSender
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlin.time.Instant
import kotlinx.serialization.json.JsonObject

/** Sends edits as they were stored. */
internal class EditSender(private val rows: RowSender) {
    /** The row as the server has it afterwards, or null when it is deleted. */
    suspend fun send(edit: WaitingEdit): Either<DomainError, JsonObject?> = send(edit, edit.madeAt)

    /**
     * Sends an edit that the user makes right now. The server then does not refuse it because the
     * clock of this device is behind.
     */
    suspend fun sendNow(edit: WaitingEdit): Either<DomainError, JsonObject?> =
        send(edit).let { sent ->
            val isRefused = edit.body != null && sent == DomainError.InUse.left()
            if (isRefused) send(edit, editedAt = null) else sent
        }

    private suspend fun send(
        edit: WaitingEdit,
        editedAt: Instant?,
    ): Either<DomainError, JsonObject?> {
        val kind = RowKind.writable.getValue(edit.kind)
        return if (edit.body == null) rows.delete(kind, edit.rowId, editedAt).map { null }
        else rows.put(kind, edit.rowId, edit.body, editedAt) { it.toRow(edit) }
    }
}

package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val PREFIX = "waiting-"

/** True for a photo that this device did not upload yet. The server never makes such an id. */
internal val ImageId.isWaiting: Boolean
    get() = value.startsWith(PREFIX)

/** The photos that were chosen without the server. [online] uploads them. */
@OptIn(ExperimentalUuidApi::class)
internal class WaitingPhotos(
    private val store: LocalStore,
    private val files: PhotoFiles,
    private val online: ImageRepository,
    private val clock: Clock = Clock.System,
) {
    private val idInJson = Regex("\"($PREFIX[0-9a-f-]+)\"")

    suspend fun add(file: ByteArray): ImageId {
        // Those of forms that were never saved.
        if (store.transaction { edits().isEmpty() }) files.deleteBefore(clock.now() - KEPT_FOR)
        val id = ImageId(PREFIX + Uuid.random())
        files.save(id.value, file)
        return id
    }

    /** Deletes a photo, unless an edit that waits shows it. */
    suspend fun delete(id: ImageId): Either<DomainError, Unit> {
        val isUsed = store.transaction { edits().any { id.value in it.body.orEmpty() } }
        val uploaded = uploadedAs(id.value)
        return when {
            isUsed -> DomainError.InUse.left()
            uploaded != null -> online.delete(ImageId(uploaded))
            else -> files.delete(id.value).right()
        }
    }

    /**
     * Uploads the photos in [edit], and gives the edit with the ids that they got. A photo that the
     * server cannot use is left out.
     */
    suspend fun upload(edit: WaitingEdit): Either<DomainError, WaitingEdit> = either {
        val ids = idInJson.findAll(edit.body.orEmpty()).map { it.groupValues[1] }.toSet()
        val body =
            ids.fold(edit.body) { body, id ->
                val uploaded = uploadedAs(id) ?: uploadFile(id).bind()
                body?.replace("\"$id\"", uploaded?.let { "\"$it\"" } ?: "null")
            }
        edit.copy(body = body)
    }

    suspend fun clear() = files.deleteBefore(Instant.DISTANT_FUTURE)

    private suspend fun uploadedAs(id: String): String? = store.transaction { get("photo:$id") }

    private suspend fun uploadFile(id: String): Either<DomainError, String?> = either {
        val result = files.read(id)?.let { online.upload(it) }
        val error = result?.leftOrNull()
        if (error != null && (error.isTemporary || error is DomainError.Unauthorized)) raise(error)
        val uploaded = result?.getOrNull()?.value
        store.transaction {
            // A form that is still open may use the old id again.
            if (uploaded != null) set("photo:$id", uploaded) else countRefused()
        }
        files.delete(id)
        uploaded
    }

    private companion object {
        val KEPT_FOR = 7.days
    }
}

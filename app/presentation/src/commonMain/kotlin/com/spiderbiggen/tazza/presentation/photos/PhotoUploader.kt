package com.spiderbiggen.tazza.presentation.photos

import arrow.core.Either
import arrow.core.left
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Reads the file of a photo the user chose. Null when it cannot be read. */
internal typealias ReadPhoto = suspend () -> ByteArray?

/**
 * Uploads the photo the user chose for a form. [onStatus] gets what is going on, and [onUploaded]
 * the stored photo.
 */
internal class PhotoUploader(
    private val images: ImageRepository,
    private val scope: CoroutineScope,
    private val onStatus: (PhotoStatus) -> Unit,
    private val onUploaded: (ImageId) -> Unit,
) {
    fun upload(read: ReadPhoto) {
        onStatus(PhotoStatus.Uploading)
        scope.launch {
            val result = send(read())
            result.onRight(onUploaded)
            onStatus(result.fold({ PhotoStatus.Failed(it) }, { PhotoStatus.Idle }))
        }
    }

    private suspend fun send(file: ByteArray?): Either<ErrorMessage, ImageId> =
        if (file == null) ErrorMessage.PhotoUnusable.left()
        else
            images.upload(file).mapLeft { error ->
                if (error is DomainError.Invalid) ErrorMessage.PhotoUnusable
                else error.toPersonalErrorMessage()
            }
}

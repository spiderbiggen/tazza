package com.spiderbiggen.tazza.presentation.photos

import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlinx.serialization.Serializable

/**
 * The photo in a form, which has the [id] of a stored one or none. [replaced] has the photos that
 * were in the form before.
 */
@Serializable
internal data class PhotoForm(
    val id: String? = null,
    val replaced: Set<String> = emptySet(),
) {
    val image: ImageId?
        get() = id?.let(::ImageId)

    /** The form with another photo, or without one when [image] is null. */
    fun with(image: ImageId?): PhotoForm =
        PhotoForm(image?.value, replaced + listOfNotNull(id) - setOfNotNull(image?.value))
}

/** What is going on with a photo the user chose. */
internal sealed interface PhotoStatus {
    data object Idle : PhotoStatus

    data object Uploading : PhotoStatus

    data class Failed(val message: ErrorMessage) : PhotoStatus

    /** The status after a new login, which solves an expired one. */
    fun afterLogin(): PhotoStatus = if (this == Failed(ErrorMessage.LoginExpired)) Idle else this
}

/**
 * Deletes the photos that [photo] replaced, for when the form is stored. The server refuses that
 * while something else shows one, so a failure means nothing to the user.
 */
internal suspend fun ImageRepository.deleteReplaced(photo: PhotoForm) =
    photo.replaced.forEach { delete(ImageId(it)) }

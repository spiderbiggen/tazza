package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.presentation.photos.PhotoStatus

/** How far a form for a shared row is with loading, with sending and with a photo. */
internal data class FormProgress(
    /** Why the values of an existing row are not there. */
    val loadError: ErrorMessage? = null,
    val status: SendStatus = SendStatus.Idle,
    val photo: PhotoStatus = PhotoStatus.Idle,
) {
    /** What is left of it after a login. */
    fun afterLogin() = copy(status = status.afterLogin(), photo = photo.afterLogin())
}

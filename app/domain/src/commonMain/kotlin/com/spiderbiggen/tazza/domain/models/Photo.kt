package com.spiderbiggen.tazza.domain.models

/** The sizes in which the server keeps a photo. */
enum class PhotoSize {
    /** For lists, at most 256 pixels wide and high. */
    Thumb,
    /** At most 1024 pixels wide and high. */
    Full,
}

/** One size of a stored photo. Its content never changes. */
data class Photo(val id: ImageId, val size: PhotoSize)

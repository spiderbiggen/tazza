package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId

/** The photos of beans and roasters. */
interface ImageRepository {
    /**
     * Stores a photo from a JPEG, PNG or WebP [file]. Gives [DomainError.Invalid] when the server
     * cannot use the file.
     */
    suspend fun upload(file: ByteArray): Either<DomainError, ImageId>

    /** Deletes a photo, or gives [DomainError.InUse] while a bean or roaster shows it. */
    suspend fun delete(id: ImageId): Either<DomainError, Unit>
}

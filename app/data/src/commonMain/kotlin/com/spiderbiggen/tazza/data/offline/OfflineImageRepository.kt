package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.repositories.ImageRepository

/** Keeps photos on the device while [online] cannot be reached. */
internal class OfflineImageRepository(
    private val online: ImageRepository,
    private val photos: WaitingPhotos,
    private val owner: StoreOwner,
) : ImageRepository {
    override suspend fun upload(file: ByteArray): Either<DomainError, ImageId> =
        online
            .upload(file)
            .fold(
                ifLeft = { error ->
                    val canWait = error is DomainError.Unavailable && owner.knownUser() != null
                    if (canWait) photos.add(file).right() else error.left()
                },
                ifRight = { it.right() },
            )

    override suspend fun delete(id: ImageId): Either<DomainError, Unit> =
        if (id.isWaiting) photos.delete(id) else online.delete(id)
}

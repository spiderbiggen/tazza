package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId

/** The roasters in the shared catalog. */
interface RoasterRepository {
    suspend fun getRoasters(): Either<DomainError, List<Roaster>>

    suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster>

    /** Stores [roaster], replacing every field of the one with the same id. */
    suspend fun saveRoaster(roaster: Roaster): Either<DomainError, Unit>

    /** Deletes a roaster, or gives [DomainError.InUse] while a bean refers to it. */
    suspend fun deleteRoaster(id: RoasterId): Either<DomainError, Unit>
}

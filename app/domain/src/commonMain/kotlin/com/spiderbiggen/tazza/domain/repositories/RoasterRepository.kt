package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow

/** The roasters in the shared catalog. */
interface RoasterRepository {
    fun roasters(): Flow<Stored<List<Roaster>>>

    /** Stores [roaster], replacing every field of the one with the same id. */
    suspend fun saveRoaster(roaster: Roaster): Either<DomainError, Unit>

    /** Deletes a roaster, or gives [DomainError.InUse] while a bean refers to it. */
    suspend fun deleteRoaster(id: RoasterId): Either<DomainError, Unit>
}

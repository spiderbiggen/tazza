package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId

/**
 * Changes the grinder and brewer models in the shared catalog. Someone who may not change a model
 * gets [DomainError.Forbidden], and one that is still used cannot be deleted: [DomainError.InUse].
 */
interface ModelRepository {
    /** Stores [model], replacing every field of the one with the same id. */
    suspend fun saveGrinder(model: GrinderModel): Either<DomainError, Unit>

    suspend fun deleteGrinder(id: GrinderModelId): Either<DomainError, Unit>

    /** Stores [model], replacing every field of the one with the same id. */
    suspend fun saveBrewer(model: BrewerModel): Either<DomainError, Unit>

    suspend fun deleteBrewer(id: BrewerModelId): Either<DomainError, Unit>
}

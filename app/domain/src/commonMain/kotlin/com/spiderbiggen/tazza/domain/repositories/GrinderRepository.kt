package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.UserGrinder

/** Read access to grinders. */
interface GrinderRepository {
    /** The models in the shared catalog. */
    suspend fun getModels(): Either<DomainError, List<GrinderModel>>

    /** The grinders of the logged-in user. */
    suspend fun getOwnGrinders(): Either<DomainError, List<UserGrinder>>
}

package com.spiderbiggen.tazza.domain.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.domain.DomainError

/** Read access to roasters. */
interface RoasterRepository {
    suspend fun getRoasters(): Either<DomainError, List<Roaster>>

    suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster>
}

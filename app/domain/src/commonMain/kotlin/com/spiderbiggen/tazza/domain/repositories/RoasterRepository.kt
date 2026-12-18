package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId

/** Read access to roasters. */
interface RoasterRepository {
    suspend fun getRoasters(): Either<DomainError, List<Roaster>>

    suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster>
}

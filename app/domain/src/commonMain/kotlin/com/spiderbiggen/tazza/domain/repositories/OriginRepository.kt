package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Origin

/** Read access to the known origins of coffee. A bean may have another. */
interface OriginRepository {
    suspend fun getOrigins(): Either<DomainError, List<Origin>>
}

package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag

/** Read access to flavour tags. */
interface FlavorTagRepository {
    suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>>
}

package com.spiderbiggen.tazza.domain.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.domain.DomainError

/** Read access to flavour tags. */
interface FlavorTagRepository {
    suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>>
}

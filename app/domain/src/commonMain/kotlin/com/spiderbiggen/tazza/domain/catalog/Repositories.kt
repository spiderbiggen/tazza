package com.spiderbiggen.tazza.domain.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.domain.DomainError

/** Read access to roasters. */
interface RoasterRepository {
    suspend fun getRoasters(): Either<DomainError, List<Roaster>>

    suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster>
}

/** Read access to beans. */
interface BeanRepository {
    suspend fun getBeans(filter: BeanFilter = BeanFilter()): Either<DomainError, List<Bean>>

    suspend fun getBean(id: BeanId): Either<DomainError, Bean>
}

/** Read access to flavour tags. */
interface FlavorTagRepository {
    suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>>
}

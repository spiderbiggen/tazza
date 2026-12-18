package com.spiderbiggen.tazza.domain.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.domain.DomainError

/** Read access to beans. */
interface BeanRepository {
    suspend fun getBeans(filter: BeanFilter = BeanFilter()): Either<DomainError, List<Bean>>

    suspend fun getBean(id: BeanId): Either<DomainError, Bean>
}

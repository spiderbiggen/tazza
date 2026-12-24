package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError

/** The beans in the shared catalog. */
interface BeanRepository {
    suspend fun getBeans(filter: BeanFilter = BeanFilter()): Either<DomainError, List<Bean>>

    suspend fun getBean(id: BeanId): Either<DomainError, Bean>

    /**
     * Stores [bean], replacing every field of the one with the same id. Sending a bean again after
     * a lost response is therefore safe. Its roaster must exist.
     */
    suspend fun saveBean(bean: Bean): Either<DomainError, Unit>

    /**
     * Deletes a bean. Gives [DomainError.InUse] while something of the user refers to it, and
     * [DomainError.Forbidden] when it is not theirs or others use it.
     */
    suspend fun deleteBean(id: BeanId): Either<DomainError, Unit>
}

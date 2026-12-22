package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DomainError

/** The brew log of the logged-in user. */
interface BrewRepository {
    /** The user's brews of this bean, newest first. */
    suspend fun getBrews(beanId: BeanId): Either<DomainError, List<Brew>>

    /**
     * Stores [brew], replacing the one with the same id. Sending a brew again after a lost response
     * is therefore safe.
     */
    suspend fun saveBrew(brew: Brew): Either<DomainError, Unit>
}

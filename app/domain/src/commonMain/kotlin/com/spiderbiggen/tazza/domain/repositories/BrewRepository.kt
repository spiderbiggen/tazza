package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow

/** The brew log of the logged-in user. */
interface BrewRepository {
    /** The user's brews, newest first. With a [beanId], only those of that bean. */
    fun brews(beanId: BeanId? = null): Flow<Stored<List<Brew>>>

    /**
     * Stores [brew], replacing the one with the same id. Sending a brew again after a lost response
     * is therefore safe.
     */
    suspend fun saveBrew(brew: Brew): Either<DomainError, Unit>

    /** Deletes one of the user's brews. */
    suspend fun deleteBrew(id: BrewId): Either<DomainError, Unit>
}

package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import kotlinx.coroutines.flow.Flow

/** The shared brewer models and the user's own brewers. */
interface BrewerRepository {
    /** The models in the shared catalog. */
    fun models(): Flow<Stored<List<BrewerModel>>>

    /** The brewers of the logged-in user. */
    fun ownBrewers(): Flow<Stored<List<UserBrewer>>>

    /**
     * Stores [brewer] as the logged-in user's, replacing every field of the one with the same id.
     * The model of a stored brewer cannot change.
     */
    suspend fun saveBrewer(brewer: UserBrewer): Either<DomainError, Unit>

    /** Deletes one of the user's brewers. Its brews keep referring to it. */
    suspend fun deleteBrewer(id: UserBrewerId): Either<DomainError, Unit>
}

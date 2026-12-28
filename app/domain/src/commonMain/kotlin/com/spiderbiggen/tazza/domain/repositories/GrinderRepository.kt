package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlinx.coroutines.flow.Flow

/** The shared grinder models and the user's own grinders. */
interface GrinderRepository {
    /** The models in the shared catalog. */
    fun models(): Flow<Stored<List<GrinderModel>>>

    /** The grinders of the logged-in user. */
    fun ownGrinders(): Flow<Stored<List<UserGrinder>>>

    /** The settings the user normally uses, for each of their grinders that has any. */
    fun references(): Flow<Stored<Map<UserGrinderId, List<GrindReference>>>>

    /**
     * Stores [grinder] as the logged-in user's, replacing every field of the one with the same id.
     * The model of a stored grinder cannot change.
     */
    suspend fun saveGrinder(grinder: UserGrinder): Either<DomainError, Unit>

    /** Deletes one of the user's grinders. Its brews keep referring to it. */
    suspend fun deleteGrinder(id: UserGrinderId): Either<DomainError, Unit>

    /** Replaces the settings the user normally uses on one of their grinders by [references]. */
    suspend fun saveReferences(
        id: UserGrinderId,
        references: List<GrindReference>,
    ): Either<DomainError, Unit>
}

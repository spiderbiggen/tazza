package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow

/** The brew methods. */
interface MethodRepository {
    /** The built-in methods, and then those the logged-in user added. */
    fun methods(): Flow<Stored<List<Method>>>

    /** The methods the logged-in user added. */
    fun ownMethods(): Flow<Stored<List<Method>>>

    /** Adds a method of the user's own, or replaces the one with its id. */
    suspend fun saveMethod(method: Method): Either<DomainError, Unit>

    /** Deletes one of the user's own methods. The recipes and brews that use it stay. */
    suspend fun deleteMethod(id: MethodId): Either<DomainError, Unit>
}

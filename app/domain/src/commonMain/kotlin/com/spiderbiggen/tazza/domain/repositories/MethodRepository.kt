package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method

/** Read access to the brew methods. */
interface MethodRepository {
    /** The built-in methods. */
    suspend fun getMethods(): Either<DomainError, List<Method>>

    /** The methods the logged-in user added. */
    suspend fun getOwnMethods(): Either<DomainError, List<Method>>
}

package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method

/** Read access to the built-in brew methods. */
interface MethodRepository {
    suspend fun getMethods(): Either<DomainError, List<Method>>
}

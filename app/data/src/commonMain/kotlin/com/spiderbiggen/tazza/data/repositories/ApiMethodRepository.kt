package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.repositories.MethodRepository

internal class ApiMethodRepository(private val api: CatalogApi) : MethodRepository {
    override suspend fun getMethods(): Either<DomainError, List<Method>> =
        apiCall(api::listMethods) { list -> list.map { it.toDomain() } }
}

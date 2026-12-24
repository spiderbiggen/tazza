package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.repositories.MethodRepository

internal class ApiMethodRepository(
    private val api: CatalogApi,
    private val recipes: RecipesApi,
) : MethodRepository {
    override suspend fun getMethods(): Either<DomainError, List<Method>> =
        apiCall(api::listMethods) { list -> list.map { it.toDomain() } }

    override suspend fun getOwnMethods(): Either<DomainError, List<Method>> =
        apiCall(recipes::listUserMethods) { list -> list.map { it.toDomain() } }

    override suspend fun saveMethod(method: Method): Either<DomainError, Unit> =
        apiCall({ recipes.putUserMethod(method.id.value, method.toApiFields()) }) {}

    override suspend fun deleteMethod(id: MethodId): Either<DomainError, Unit> =
        apiCall({ recipes.deleteUserMethod(id.value) }) {}
}

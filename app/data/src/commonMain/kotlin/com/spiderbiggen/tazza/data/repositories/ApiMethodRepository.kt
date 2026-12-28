package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ApiMethodRepository(
    private val recipes: RecipesApi,
    private val data: RememberedData,
) : MethodRepository {
    override fun methods(): Flow<Stored<List<Method>>> =
        combine(data.builtInMethods.stored, data.ownMethods.stored) { builtIn, own ->
            Stored(builtIn.value + own.value, builtIn.isComplete && own.isComplete)
        }

    override fun ownMethods(): Flow<Stored<List<Method>>> = data.ownMethods.stored

    override suspend fun saveMethod(method: Method): Either<DomainError, Unit> =
        apiCall({ recipes.putUserMethod(method.id.value, method.toApiFields()) }) {}
            .onRight { data.ownMethods.refresh() }

    override suspend fun deleteMethod(id: MethodId): Either<DomainError, Unit> =
        apiCall({ recipes.deleteUserMethod(id.value) }) {}.onRight { data.ownMethods.refresh() }
}

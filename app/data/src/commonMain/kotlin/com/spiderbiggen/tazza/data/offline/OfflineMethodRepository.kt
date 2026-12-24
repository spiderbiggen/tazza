package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.model.Method as ApiMethod
import com.spiderbiggen.tazza.data.api.model.MethodFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.repositories.MethodRepository

internal class OfflineMethodRepository(
    private val rows: OfflineRows,
    private val catalog: CatalogApi,
) : MethodRepository {
    override suspend fun getMethods(): Either<DomainError, List<Method>> =
        rows.shared(RowKind.SharedMethods) { catalog.listMethods() }.map { it.toMethods() }

    override suspend fun getOwnMethods(): Either<DomainError, List<Method>> =
        rows.personal(RowKind.Methods).map { it.toMethods() }

    override suspend fun saveMethod(method: Method): Either<DomainError, Unit> =
        rows.put(
            RowKind.Methods,
            method.id.value,
            MethodFields.serializer(),
            method.toApiFields(),
        )

    override suspend fun deleteMethod(id: MethodId): Either<DomainError, Unit> =
        rows.deletePersonal(RowKind.Methods, id.value)

    private fun List<ApiMethod>.toMethods() = sortedByName { it.name }.map { it.toDomain() }
}

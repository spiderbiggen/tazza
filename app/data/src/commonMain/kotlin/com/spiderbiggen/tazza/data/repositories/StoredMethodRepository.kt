package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.Method as ApiMethod
import com.spiderbiggen.tazza.data.api.model.MethodFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal class StoredMethodRepository(private val rows: RowSource) : MethodRepository {
    override fun methods(): Flow<Stored<List<Method>>> =
        combine(
            rows.rows(RowKind.SharedMethods),
            rows.rows(RowKind.Methods),
        ) { builtIn, own ->
            Stored(
                builtIn.value.toMethods() + own.value.toMethods(),
                builtIn.isComplete && own.isComplete,
            )
        }

    override fun ownMethods(): Flow<Stored<List<Method>>> =
        rows.rows(RowKind.Methods).map { stored -> stored.map { it.toMethods() } }

    override suspend fun saveMethod(method: Method): Either<DomainError, Unit> =
        rows.put(
            RowKind.Methods,
            method.id.value,
            MethodFields.serializer(),
            method.toApiFields(),
        )

    override suspend fun deleteMethod(id: MethodId): Either<DomainError, Unit> =
        rows.delete(RowKind.Methods, id.value)

    private fun List<ApiMethod>.toMethods() = sortedByName { it.name }.map { it.toDomain() }
}

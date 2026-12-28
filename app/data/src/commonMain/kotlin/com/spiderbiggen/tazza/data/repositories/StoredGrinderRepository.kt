package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.UserGrinderFields
import com.spiderbiggen.tazza.data.mapping.toApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer

private typealias ApiGrindReference = com.spiderbiggen.tazza.data.api.model.GrindReference

internal class StoredGrinderRepository(private val rows: RowSource) : GrinderRepository {
    override fun models(): Flow<Stored<List<GrinderModel>>> =
        rows.rows(RowKind.Grinders).map { stored ->
            stored.map { list ->
                list.sortedByName { "${it.brand} ${it.name}" }.map { it.toDomain() }
            }
        }

    override fun ownGrinders(): Flow<Stored<List<UserGrinder>>> =
        rows.rows(RowKind.UserGrinders).map { stored ->
            stored.map { list ->
                list.sortedWith(compareBy({ it.createdAt }, { it.id })).map { it.toDomain() }
            }
        }

    override fun references(): Flow<Stored<Map<UserGrinderId, List<GrindReference>>>> =
        rows.rows(RowKind.References).map { stored ->
            stored.map { list ->
                list.associate { row ->
                    UserGrinderId(row.userGrinderId) to row.references.map { it.toDomain() }
                }
            }
        }

    override suspend fun saveGrinder(grinder: UserGrinder): Either<DomainError, Unit> =
        rows.put(
            RowKind.UserGrinders,
            grinder.id.value,
            UserGrinderFields.serializer(),
            grinder.toApiFields(),
        )

    override suspend fun deleteGrinder(id: UserGrinderId): Either<DomainError, Unit> =
        rows.delete(RowKind.UserGrinders, id.value)

    override suspend fun saveReferences(
        id: UserGrinderId,
        references: List<GrindReference>,
    ): Either<DomainError, Unit> =
        rows.put(
            RowKind.References,
            id.value,
            ListSerializer(ApiGrindReference.serializer()),
            references.map { it.toApi() },
        )
}

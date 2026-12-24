package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.model.UserGrinderFields
import com.spiderbiggen.tazza.data.mapping.toApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.serialization.builtins.ListSerializer

private typealias ApiGrindReference = com.spiderbiggen.tazza.data.api.model.GrindReference

internal class OfflineGrinderRepository(
    private val rows: OfflineRows,
    private val catalog: CatalogApi,
) : GrinderRepository {
    override suspend fun getModels(): Either<DomainError, List<GrinderModel>> =
        rows
            .shared(RowKind.Grinders) { catalog.listGrinders() }
            .map { list -> list.sortedByName { "${it.brand} ${it.name}" }.map { it.toDomain() } }

    override suspend fun getOwnGrinders(): Either<DomainError, List<UserGrinder>> =
        rows.personal(RowKind.UserGrinders).map { list ->
            list.sortedWith(compareBy({ it.createdAt }, { it.id })).map { it.toDomain() }
        }

    override suspend fun saveGrinder(grinder: UserGrinder): Either<DomainError, Unit> =
        rows.put(
            RowKind.UserGrinders,
            grinder.id.value,
            UserGrinderFields.serializer(),
            grinder.toApiFields(),
        )

    override suspend fun deleteGrinder(id: UserGrinderId): Either<DomainError, Unit> =
        rows.deletePersonal(RowKind.UserGrinders, id.value)

    override suspend fun getReferences(
        id: UserGrinderId
    ): Either<DomainError, List<GrindReference>> =
        rows.personal(RowKind.References).map { list ->
            list.find { it.userGrinderId == id.value }?.references.orEmpty().map { it.toDomain() }
        }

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

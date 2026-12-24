package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.model.RoasterFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository

internal class OfflineRoasterRepository(
    private val rows: OfflineRows,
    private val api: CatalogApi,
    private val changes: CatalogChanges,
) : RoasterRepository {
    override suspend fun getRoasters(): Either<DomainError, List<Roaster>> =
        rows
            .shared(RowKind.Roasters) { api.listRoasters() }
            .map { list -> list.sortedByName { it.name }.map { it.toDomain() } }

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        rows
            .sharedRow(RowKind.Roasters, id.value) { api.getRoaster(id.value) }
            .map { it.toDomain() }

    override suspend fun saveRoaster(roaster: Roaster): Either<DomainError, Unit> =
        rows
            .put(
                RowKind.Roasters,
                roaster.id.value,
                RoasterFields.serializer(),
                roaster.toApiFields(),
            )
            .onRight { changes.announce() }

    override suspend fun deleteRoaster(id: RoasterId): Either<DomainError, Unit> =
        rows.deleteShared(RowKind.Roasters, id.value).onRight { changes.announce() }
}

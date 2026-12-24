package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository

internal class ApiRoasterRepository(
    private val api: CatalogApi,
    private val changes: CatalogChanges,
) : RoasterRepository {
    override suspend fun getRoasters(): Either<DomainError, List<Roaster>> =
        apiCall(api::listRoasters) { list -> list.map { it.toDomain() } }

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        apiCall({ api.getRoaster(id.value) }) { it.toDomain() }

    override suspend fun saveRoaster(roaster: Roaster): Either<DomainError, Unit> =
        apiCall({ api.putRoaster(roaster.id.value, roaster.toApiFields()) }) {}
            .onRight { changes.announce() }

    override suspend fun deleteRoaster(id: RoasterId): Either<DomainError, Unit> =
        apiCall({ api.deleteRoaster(id.value) }) {}.onRight { changes.announce() }
}

package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.flow.Flow

internal class ApiRoasterRepository(
    private val api: CatalogApi,
    private val data: RememberedData,
) : RoasterRepository {
    override fun roasters(): Flow<Stored<List<Roaster>>> = data.roasters.stored

    override suspend fun saveRoaster(roaster: Roaster): Either<DomainError, Unit> =
        apiCall({ api.putRoaster(roaster.id.value, roaster.toApiFields()) }) {}
            .onRight { data.roasters.refresh() }

    override suspend fun deleteRoaster(id: RoasterId): Either<DomainError, Unit> =
        apiCall({ api.deleteRoaster(id.value) }) {}.onRight { data.roasters.refresh() }
}

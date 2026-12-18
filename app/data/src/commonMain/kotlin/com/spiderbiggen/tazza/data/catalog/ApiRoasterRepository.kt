package com.spiderbiggen.tazza.data.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.domain.DomainError
import com.spiderbiggen.tazza.domain.catalog.Roaster
import com.spiderbiggen.tazza.domain.catalog.RoasterId
import com.spiderbiggen.tazza.domain.catalog.RoasterRepository

internal class ApiRoasterRepository(private val api: CatalogApi) : RoasterRepository {
    override suspend fun getRoasters(): Either<DomainError, List<Roaster>> =
        apiCall(api::listRoasters) { list -> list.map { it.toDomain() } }

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        apiCall({ api.getRoaster(id.value) }) { it.toDomain() }
}

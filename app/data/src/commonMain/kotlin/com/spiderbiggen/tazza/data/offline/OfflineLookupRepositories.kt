package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository

internal class OfflineFlavorTagRepository(
    private val rows: OfflineRows,
    private val api: CatalogApi,
) : FlavorTagRepository {
    override suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>> =
        rows
            .shared(RowKind.FlavorTags) { api.listFlavorTags() }
            .map { list -> list.map { it.toDomain() } }
}

internal class OfflineOriginRepository(
    private val rows: OfflineRows,
    private val api: CatalogApi,
) : OriginRepository {
    override suspend fun getOrigins(): Either<DomainError, List<Origin>> =
        rows
            .shared(RowKind.Origins) { api.listOrigins() }
            .map { list -> list.map { Origin(it.country, it.region) } }
}

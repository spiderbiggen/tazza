package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.repositories.OriginRepository

internal class ApiOriginRepository(private val api: CatalogApi) : OriginRepository {
    override suspend fun getOrigins(): Either<DomainError, List<Origin>> =
        apiCall({ api.listOrigins() }) { list -> list.map { Origin(it.country, it.region) } }
}

package com.spiderbiggen.tazza.data.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.domain.DomainError
import com.spiderbiggen.tazza.domain.catalog.FlavorTag
import com.spiderbiggen.tazza.domain.catalog.FlavorTagRepository

internal class ApiFlavorTagRepository(private val api: CatalogApi) : FlavorTagRepository {
    override suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>> =
        apiCall(api::listFlavorTags) { list -> list.map { it.toDomain() } }
}

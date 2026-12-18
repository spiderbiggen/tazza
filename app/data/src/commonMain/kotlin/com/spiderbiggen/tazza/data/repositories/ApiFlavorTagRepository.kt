package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository

internal class ApiFlavorTagRepository(private val api: CatalogApi) : FlavorTagRepository {
    override suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>> =
        apiCall(api::listFlavorTags) { list -> list.map { it.toDomain() } }
}

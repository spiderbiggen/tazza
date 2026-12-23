package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.GearApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository

internal class ApiBrewerRepository(private val catalog: CatalogApi, private val gear: GearApi) :
    BrewerRepository {
    override suspend fun getModels(): Either<DomainError, List<BrewerModel>> =
        apiCall(catalog::listBrewers) { list -> list.map { it.toDomain() } }

    override suspend fun getOwnBrewers(): Either<DomainError, List<UserBrewer>> =
        apiCall(gear::listUserBrewers) { list -> list.map { it.toDomain() } }

    override suspend fun saveBrewer(brewer: UserBrewer): Either<DomainError, Unit> =
        apiCall({ gear.putUserBrewer(brewer.id.value, brewer.toApiFields()) }) {}

    override suspend fun deleteBrewer(id: UserBrewerId): Either<DomainError, Unit> =
        apiCall({ gear.deleteUserBrewer(id.value) }) {}
}

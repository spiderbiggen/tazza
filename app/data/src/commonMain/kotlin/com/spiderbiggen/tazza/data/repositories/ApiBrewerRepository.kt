package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.GearApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import kotlinx.coroutines.flow.Flow

internal class ApiBrewerRepository(
    private val gear: GearApi,
    private val data: RememberedData,
) : BrewerRepository {
    override fun models(): Flow<Stored<List<BrewerModel>>> = data.brewerModels.stored

    override fun ownBrewers(): Flow<Stored<List<UserBrewer>>> = data.ownBrewers.stored

    override suspend fun saveBrewer(brewer: UserBrewer): Either<DomainError, Unit> =
        apiCall({ gear.putUserBrewer(brewer.id.value, brewer.toApiFields()) }) {}
            .onRight { data.ownBrewers.refresh() }

    override suspend fun deleteBrewer(id: UserBrewerId): Either<DomainError, Unit> =
        apiCall({ gear.deleteUserBrewer(id.value) }) {}.onRight { data.ownBrewers.refresh() }
}

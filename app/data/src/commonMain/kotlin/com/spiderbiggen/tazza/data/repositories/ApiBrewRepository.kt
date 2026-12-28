package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.BrewsApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ApiBrewRepository(private val api: BrewsApi, private val data: RememberedData) :
    BrewRepository {
    override fun brews(beanId: BeanId?): Flow<Stored<List<Brew>>> =
        data.brews.stored.map { stored ->
            stored.map { all -> all.filter { beanId == null || it.beanId == beanId } }
        }

    override suspend fun saveBrew(brew: Brew): Either<DomainError, Unit> =
        apiCall({ api.putBrew(brew.id.value, brew.toApiFields()) }) {}
            .onRight { data.brews.refresh() }

    override suspend fun deleteBrew(id: BrewId): Either<DomainError, Unit> =
        apiCall({ api.deleteBrew(id.value) }) {}.onRight { data.brews.refresh() }
}

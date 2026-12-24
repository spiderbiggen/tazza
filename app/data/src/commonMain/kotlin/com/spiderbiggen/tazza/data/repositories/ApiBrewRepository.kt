package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.BrewsApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BrewRepository

internal class ApiBrewRepository(private val api: BrewsApi) : BrewRepository {
    override suspend fun getBrews(beanId: BeanId?): Either<DomainError, List<Brew>> =
        apiCall({ api.listBrews(beanId = beanId?.value) }) { list -> list.map { it.toDomain() } }

    override suspend fun saveBrew(brew: Brew): Either<DomainError, Unit> =
        apiCall({ api.putBrew(brew.id.value, brew.toApiFields()) }) {}

    override suspend fun deleteBrew(id: BrewId): Either<DomainError, Unit> =
        apiCall({ api.deleteBrew(id.value) }) {}
}

package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import kotlinx.coroutines.flow.Flow

internal class ApiBeanRepository(
    private val api: CatalogApi,
    private val data: RememberedData,
) : BeanRepository {
    override fun beans(): Flow<Stored<List<Bean>>> = data.beans.stored

    override suspend fun saveBean(bean: Bean): Either<DomainError, Unit> =
        apiCall({ api.putBean(bean.id.value, bean.toApiFields()) }) {}
            .onRight { data.beans.refresh() }

    override suspend fun deleteBean(id: BeanId): Either<DomainError, Unit> =
        apiCall({ api.deleteBean(id.value) }) {}.onRight { data.beans.refresh() }
}

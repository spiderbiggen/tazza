package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toApiValue
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges

internal class ApiBeanRepository(
    private val api: CatalogApi,
    private val changes: CatalogChanges,
) : BeanRepository {
    override suspend fun getBeans(filter: BeanFilter): Either<DomainError, List<Bean>> =
        apiCall({
            api.listBeans(
                barcode = filter.barcode,
                roastLevel = filter.roastLevel?.toApiValue(),
                originCountry = filter.originCountry,
                process = filter.process,
                flavorTags =
                    filter.flavorTags.takeIf { it.isNotEmpty() }?.joinToString(",") { it.value },
            )
        }) { list ->
            list.map { it.toDomain() }
        }

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        apiCall({ api.getBean(id.value) }) { it.toDomain() }

    override suspend fun saveBean(bean: Bean): Either<DomainError, Unit> =
        apiCall({ api.putBean(bean.id.value, bean.toApiFields()) }) {}
            .onRight { changes.announce() }

    override suspend fun deleteBean(id: BeanId): Either<DomainError, Unit> =
        apiCall({ api.deleteBean(id.value) }) {}.onRight { changes.announce() }
}

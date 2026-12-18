package com.spiderbiggen.tazza.data.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.domain.DomainError
import com.spiderbiggen.tazza.domain.catalog.Bean
import com.spiderbiggen.tazza.domain.catalog.BeanFilter
import com.spiderbiggen.tazza.domain.catalog.BeanId
import com.spiderbiggen.tazza.domain.catalog.BeanRepository

internal class ApiBeanRepository(private val api: CatalogApi) : BeanRepository {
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
}

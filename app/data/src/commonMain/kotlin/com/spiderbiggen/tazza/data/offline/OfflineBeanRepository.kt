package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.model.BeanFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges

internal class OfflineBeanRepository(
    private val rows: OfflineRows,
    private val api: CatalogApi,
    private val changes: CatalogChanges,
) : BeanRepository {
    override suspend fun getBeans(filter: BeanFilter): Either<DomainError, List<Bean>> =
        rows
            .shared(RowKind.Beans) { api.listBeans() }
            .map { beans ->
                beans.sortedByName { it.name }.map { it.toDomain() }.filter(filter::matches)
            }

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        rows.sharedRow(RowKind.Beans, id.value) { api.getBean(id.value) }.map { it.toDomain() }

    override suspend fun saveBean(bean: Bean): Either<DomainError, Unit> =
        rows
            .put(RowKind.Beans, bean.id.value, BeanFields.serializer(), bean.toApiFields())
            .onRight { changes.announce() }

    override suspend fun deleteBean(id: BeanId): Either<DomainError, Unit> =
        rows.deleteShared(RowKind.Beans, id.value).onRight { changes.announce() }
}

private fun BeanFilter.matches(bean: Bean): Boolean =
    listOf(
            barcode to bean.barcode,
            roastLevel to bean.roastLevel,
            originCountry to bean.originCountry,
            process to bean.process,
        )
        .all { (wanted, actual) -> wanted == null || wanted == actual } &&
        (flavorTags.isEmpty() || bean.flavorTags.any { it in flavorTags })

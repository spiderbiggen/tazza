package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.BeanFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class StoredBeanRepository(private val rows: RowSource) : BeanRepository {
    override fun beans(): Flow<Stored<List<Bean>>> =
        rows.rows(RowKind.Beans).map { stored ->
            stored.map { list -> list.sortedByName { it.name }.map { it.toDomain() } }
        }

    override suspend fun saveBean(bean: Bean): Either<DomainError, Unit> =
        rows.put(RowKind.Beans, bean.id.value, BeanFields.serializer(), bean.toApiFields())

    override suspend fun deleteBean(id: BeanId): Either<DomainError, Unit> =
        rows.delete(RowKind.Beans, id.value)
}

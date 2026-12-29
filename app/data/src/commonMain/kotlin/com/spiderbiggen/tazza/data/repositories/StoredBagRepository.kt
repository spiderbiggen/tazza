package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.Bag as ApiBag
import com.spiderbiggen.tazza.data.api.model.BagFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class StoredBagRepository(private val rows: RowSource) : BagRepository {
    override fun bags(beanId: BeanId?): Flow<Stored<List<Bag>>> =
        rows.rows(RowKind.Bags).map { stored -> stored.map { it.toBags(beanId) } }

    override suspend fun saveBag(bag: Bag): Either<DomainError, Unit> =
        rows.put(RowKind.Bags, bag.id.value, BagFields.serializer(), bag.toApiFields())

    override suspend fun deleteBag(id: BagId): Either<DomainError, Unit> =
        rows.delete(RowKind.Bags, id.value)

    private fun List<ApiBag>.toBags(beanId: BeanId?): List<Bag> = filter {
        beanId == null || it.beanId == beanId.value
    }
        // The latest roast first and those without a date last, like the API.
        .sortedWith(compareBy({ it.roastedOn }, { it.createdAt }, { it.id }))
        .reversed()
        .map { it.toDomain() }
}

package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.BagFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository

internal class OfflineBagRepository(private val rows: OfflineRows) : BagRepository {
    override suspend fun getBags(beanId: BeanId?): Either<DomainError, List<Bag>> =
        rows.personal(RowKind.Bags).map { bags ->
            bags
                .filter { beanId == null || it.beanId == beanId.value }
                // The latest roast first and those without a date last, like the API.
                .sortedWith(compareBy({ it.roastedOn }, { it.createdAt }, { it.id }))
                .reversed()
                .map { it.toDomain() }
        }

    override suspend fun saveBag(bag: Bag): Either<DomainError, Unit> =
        rows.put(RowKind.Bags, bag.id.value, BagFields.serializer(), bag.toApiFields())

    override suspend fun deleteBag(id: BagId): Either<DomainError, Unit> =
        rows.deletePersonal(RowKind.Bags, id.value)
}

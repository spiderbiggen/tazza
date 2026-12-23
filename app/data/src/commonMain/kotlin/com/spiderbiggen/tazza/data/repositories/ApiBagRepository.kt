package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.BagsApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository

internal class ApiBagRepository(private val api: BagsApi) : BagRepository {
    override suspend fun getBags(beanId: BeanId?): Either<DomainError, List<Bag>> =
        apiCall({ api.listBags(beanId = beanId?.value) }) { list -> list.map { it.toDomain() } }

    override suspend fun saveBag(bag: Bag): Either<DomainError, Unit> =
        apiCall({ api.putBag(bag.id.value, bag.toApiFields()) }) {}

    override suspend fun deleteBag(id: BagId): Either<DomainError, Unit> =
        apiCall({ api.deleteBag(id.value) }) {}
}

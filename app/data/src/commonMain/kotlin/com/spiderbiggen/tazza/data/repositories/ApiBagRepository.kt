package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.BagsApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ApiBagRepository(private val api: BagsApi, private val data: RememberedData) :
    BagRepository {
    override fun bags(beanId: BeanId?): Flow<Stored<List<Bag>>> =
        data.bags.stored.map { stored ->
            stored.map { all -> all.filter { beanId == null || it.beanId == beanId } }
        }

    override suspend fun saveBag(bag: Bag): Either<DomainError, Unit> =
        apiCall({ api.putBag(bag.id.value, bag.toApiFields()) }) {}.onRight { data.bags.refresh() }

    override suspend fun deleteBag(id: BagId): Either<DomainError, Unit> =
        apiCall({ api.deleteBag(id.value) }) {}.onRight { data.bags.refresh() }
}

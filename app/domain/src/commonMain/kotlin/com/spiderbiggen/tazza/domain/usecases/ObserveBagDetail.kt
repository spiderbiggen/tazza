package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagDetail
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * One bag, or null when it or its bean is not there. It is complete when the user's bags and brews
 * are; the recipes follow once the rest of [Home] is there.
 */
fun interface ObserveBagDetail {
    operator fun invoke(id: BagId): Flow<Stored<BagDetail?>>

    companion object {
        /** What to refresh for it. */
        val parts = ObserveHome.parts + DataPart.FlavorTags
    }
}

/** The [ObserveBagDetail] that reads from the repositories. */
class ObserveBagDetailInRepositories(
    private val bags: BagRepository,
    private val observeBeanDetail: ObserveBeanDetail,
    private val observeBeanBrews: ObserveBeanBrews,
    private val observeHome: ObserveHome,
) : ObserveBagDetail {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(id: BagId): Flow<Stored<BagDetail?>> =
        bags
            .bags()
            .map { stored -> stored.map { all -> all.find { it.id == id } } }
            .distinctUntilChanged()
            .flatMapLatest { stored ->
                val bag = stored.value
                if (bag == null) flowOf(Stored(null, stored.isComplete)) else observeDetail(bag)
            }

    private fun observeDetail(bag: Bag): Flow<Stored<BagDetail?>> =
        combine(
            observeBeanDetail(bag.beanId),
            observeBeanBrews(bag.beanId),
            if (bag.isFinished) flowOf(null) else observeHome(),
        ) { bean, brews, home ->
            val recipes = home?.takeIf { it.isComplete }?.value?.recipesFor(bag.id).orEmpty()
            val detail = bean.value?.let { BagDetail(bag, it, brews.value, recipes) }
            Stored(detail, isComplete = detail != null && brews.isComplete)
        }
}

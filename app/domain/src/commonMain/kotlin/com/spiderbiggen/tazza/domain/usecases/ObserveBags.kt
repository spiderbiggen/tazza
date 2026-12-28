package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagOverview
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.FinishedBean
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The user's bags with what follows from the brews from them. It is complete once the bags and
 * brews are there; a bag is left out while its bean is not.
 */
fun interface ObserveBags {
    operator fun invoke(): Flow<Stored<Bags>>

    companion object {
        /** What to refresh for it. */
        val parts = ObserveBeans.parts + setOf(DataPart.Bags, DataPart.Brews)
    }
}

/** The [ObserveBags] that reads from the repositories. */
class ObserveBagsInRepositories(
    private val bags: BagRepository,
    private val brews: BrewRepository,
    private val observeBeans: ObserveBeans,
) : ObserveBags {
    override fun invoke(): Flow<Stored<Bags>> =
        combine(bags.bags(), brews.brews(), observeBeans()) { bags, brews, beans ->
            val beansById = beans.value.associateBy { it.bean.id }
            val (finished, open) =
                overviews(bags.value, brews.value, beansById).partition { it.bag.isFinished }
            val perBean =
                finished.groupBy { it.bean }.map { (bean, own) -> FinishedBean(bean, own) }
            Stored(Bags(open, perBean), isComplete = bags.isComplete && brews.isComplete)
        }
}

/** The [bags] with their beans and what follows from the [brews], in the same order. */
internal fun overviews(
    bags: List<Bag>,
    brews: List<Brew>,
    beans: Map<BeanId, BeanWithRoaster>,
): List<BagOverview> = bags.mapNotNull { bag ->
    // The bean can arrive a moment after the bag.
    beans[bag.beanId]?.let { bean ->
        val fromBag = brews.filter { it.bagId == bag.id }
        BagOverview(
            bag = bag,
            bean = bean,
            gramsLeft = bag.gramsLeft(fromBag),
            brewCount = fromBag.size,
            scores = fromBag.mapNotNull { it.score },
        )
    }
}

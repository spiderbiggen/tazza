package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagOverview
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinishedBean
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Loads the user's bags with what follows from the brews from them. */
fun interface GetBags {
    suspend operator fun invoke(): Either<DomainError, Bags>
}

/** The [GetBags] that reads from the repositories. */
class GetBagsFromRepositories(
    private val bags: BagRepository,
    private val brews: BrewRepository,
    private val getBeans: GetBeans,
) : GetBags {
    override suspend fun invoke(): Either<DomainError, Bags> = coroutineScope {
        val bags = async { bags.getBags() }
        val brews = async { brews.getBrews() }
        val beans = async { getBeans() }
        either {
            val ownBags = bags.await().bind()
            val brewed = brews.await().bind()
            val beansById = beans.await().bind().associateBy { it.bean.id }
            val (finished, open) =
                overviews(ownBags, brewed, beansById).partition { it.bag.isFinished }
            Bags(open, finished.groupBy { it.bean }.map { (bean, own) -> FinishedBean(bean, own) })
        }
    }
}

/** The [bags] with their beans and what follows from the [brews], in the same order. */
internal fun overviews(
    bags: List<Bag>,
    brews: List<Brew>,
    beans: Map<BeanId, BeanWithRoaster>,
): List<BagOverview> = bags.mapNotNull { bag ->
    // The catalog keeps a bean as long as there is a bag of it.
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

package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * A [bag] with the facts of its [bean] and all [brews] of that bean, also those from other bags.
 * [recipes] are the ways to brew it, none when it is finished.
 */
data class BagDetail(
    val bag: Bag,
    val bean: BeanDetail,
    val brews: BeanBrews,
    val recipes: List<Recommendation> = emptyList(),
) {
    val gramsLeft: Double?
        get() = bag.gramsLeft(brews.brews)

    /** How often the latest dose of the bean still fits in what is left. */
    val brewsLeft: Int?
        get() = gramsLeft?.let { left ->
            brews.brews.firstOrNull()?.let { (left / it.doseG).toInt() }
        }
}

/**
 * Loads one bag. A bag that is not the user's gives [DomainError.NotFound]. When only the recipes
 * cannot be loaded, it has none.
 */
fun interface GetBagDetail {
    suspend operator fun invoke(id: BagId): Either<DomainError, BagDetail>
}

/** The [GetBagDetail] that reads from the repositories. */
class GetBagDetailFromRepositories(
    private val bags: BagRepository,
    private val getBeanDetail: GetBeanDetail,
    private val getBeanBrews: GetBeanBrews,
    private val getHome: GetHome,
) : GetBagDetail {
    override suspend fun invoke(id: BagId): Either<DomainError, BagDetail> = either {
        // The API has no request for a single bag, because a user has few.
        val bag = ensureNotNull(bags.getBags().bind().find { it.id == id }) { DomainError.NotFound }
        coroutineScope {
            val bean = async { getBeanDetail(bag.beanId) }
            val brews = async { getBeanBrews(bag.beanId) }
            val home = async { if (bag.isFinished) null else getHome().getOrNull() }
            BagDetail(
                bag,
                bean.await().bind(),
                brews.await().bind(),
                home.await()?.recipesFor(id).orEmpty(),
            )
        }
    }
}

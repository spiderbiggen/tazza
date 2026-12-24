package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlinx.datetime.LocalDate

/**
 * How to brew the coffee from [bag] with [method]. [grinder] is null when the user has none, and
 * [grind] when nothing is known to start from. [waterTempC] is null when the recipe has none or the
 * user's brewers do not tell theirs.
 */
data class Recommendation(
    val bag: BagOverview,
    val method: Method,
    val recipe: Recipe?,
    val waterTempC: Double?,
    val grinder: OwnGrinder?,
    val grind: StartingGrind?,
) {
    /** How the coffee is [today] for the recipe, when the roast date is known. */
    fun freshness(today: LocalDate): RestStatus? =
        bag.bag.roastedOn?.let {
            RestStatus.of(it, today, recipe?.restDays ?: RestStatus.PEAK_DAYS)
        }
}

/**
 * The recommendation for a bag, method and grinder. One that is null or no longer there is chosen
 * from the latest brew that says something about it, or else it is the first. Null without an open
 * bag.
 */
fun Home.recommend(
    bagId: BagId? = null,
    methodId: MethodId? = null,
    grinderId: UserGrinderId? = null,
): Recommendation? {
    val bag = probableBag(bagId)
    val method = bag?.let { probableMethod(it.bean.bean.id, methodId) }
    return if (method == null) null
    else recommend(bag, method, probableGrinder(bag.bean.bean.id, method, grinderId))
}

private fun Home.probableBag(chosen: BagId?): BagOverview? =
    bags.find { it.bag.id == chosen }
        ?: brews.firstNotNullOfOrNull { brew -> bags.find { it.bag.id == brew.bagId } }
        ?: bags.firstOrNull()

private fun Home.probableMethod(beanId: BeanId, chosen: MethodId?): Method? =
    methods.find { it.id == chosen }
        ?: brews.newestFor(beanId).firstNotNullOfOrNull { brew ->
            methods.find { it.id == brew.methodId }
        }
        ?: methods.find { method -> gear.brewers.any { it.model.category == method.category } }
        ?: methods.firstOrNull()

private fun Home.probableGrinder(
    beanId: BeanId,
    method: Method,
    chosen: UserGrinderId?,
): OwnGrinder? =
    gear.grinders.find { it.grinder.id == chosen }
        ?: brews
            .filter { it.methodId == method.id }
            .newestFor(beanId)
            .firstNotNullOfOrNull { brew -> gear.grinders.find { it.grinder.id == brew.grinderId } }
        ?: gear.grinders.firstOrNull()

private fun Home.recommend(
    bag: BagOverview,
    method: Method,
    grinder: OwnGrinder?,
): Recommendation {
    val beanId = bag.bean.bean.id
    val recipe = recipeFor(beanId, method)
    val brewers = gear.brewers.filter { it.model.category == method.category }
    val isTempUnknown =
        brewers.isNotEmpty() && brewers.all { it.model.tempControl == TempControl.None }
    return Recommendation(
        bag = bag,
        method = method,
        recipe = recipe,
        waterTempC = recipe?.waterTempC?.takeUnless { isTempUnknown },
        grinder = grinder,
        grind = grinder?.let { startingGrind(it, beanId, method.id, recipe) },
    )
}

/** The brews with the bean and then the others, both newest first. */
private fun List<Brew>.newestFor(beanId: BeanId): List<Brew> = sortedByDescending {
    // The sort is stable.
    it.beanId == beanId
}

private fun Home.recipeFor(beanId: BeanId, method: Method): Recipe? {
    val ownedModels = gear.brewers.map { it.model.id }.toSet()
    return recipes
        .filter { it.methodId == method.id }
        .filter { it.beanId == null || it.beanId == beanId }
        .filter { it.brewerId == null || it.brewerId in ownedModels }
        .maxWithOrNull(
            compareBy(
                { it.beanId != null },
                { it.brewerId != null },
                { !it.isBuiltIn },
                { it.updatedAt },
            )
        )
}

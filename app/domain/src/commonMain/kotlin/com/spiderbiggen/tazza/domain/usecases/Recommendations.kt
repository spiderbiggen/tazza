package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlinx.datetime.LocalDate

/**
 * How to brew the coffee from [bag] with [method]. [grinder] and [brewer] are null when the user
 * has none, and [grind] when nothing is known to start from. [waterTempC] is null when the recipe
 * has none or the brewer does not tell its own.
 */
data class Recommendation(
    val bag: BagOverview,
    val method: Method,
    val recipe: Recipe?,
    val waterTempC: Double?,
    val grinder: OwnGrinder?,
    val grind: StartingGrind?,
    val brewer: OwnBrewer? = null,
) {
    /** How the coffee is [today] for the recipe, when the roast date is known. */
    fun freshness(today: LocalDate): RestStatus? =
        bag.bag.roastedOn?.let {
            RestStatus.of(it, today, recipe?.restDays ?: RestStatus.PEAK_DAYS)
        }
}

/**
 * The recommendation for a bag, method, grinder and brewer. One that is null or no longer there is
 * chosen from the latest brew that says something about it, or else it is the first. Null without
 * an open bag.
 */
fun Home.recommend(
    bagId: BagId? = null,
    methodId: MethodId? = null,
    grinderId: UserGrinderId? = null,
    brewerId: UserBrewerId? = null,
): Recommendation? {
    val bag = probableBag(bagId)
    val method = bag?.let {
        methods.find { method -> method.id == methodId }
            ?: probableMethod(methods, gear.brewers, brews, it.bean.bean.id)
    }
    return if (method == null) null
    else {
        recommend(
            bag,
            method,
            probableGrinder(bag.bean.bean.id, method, grinderId),
            probableBrewer(method, brewerId),
        )
    }
}

/**
 * What can be made of the bag with this [id]: a recommendation for each method that has a recipe.
 * Only for the methods that the user has a brewer for or has brewed with, if there are any.
 */
fun Home.recipesFor(id: BagId): List<Recommendation> {
    if (bags.none { it.bag.id == id }) return emptyList()
    val used = brews.map { it.methodId }.toSet()
    val own = methods.filter { it.id in used || brewersFor(it).isNotEmpty() }
    return own.ifEmpty { methods }.mapNotNull { recommend(id, it.id) }.filter { it.recipe != null }
}

/** The user's brewers that go with [method]. */
fun Home.brewersFor(method: Method): List<OwnBrewer> =
    gear.brewers.filter { it.model.category == method.category }

private fun Home.probableBag(chosen: BagId?): BagOverview? =
    bags.find { it.bag.id == chosen }
        ?: brews.firstNotNullOfOrNull { brew -> bags.find { it.bag.id == brew.bagId } }
        ?: bags.firstOrNull()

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

private fun Home.probableBrewer(method: Method, chosen: UserBrewerId?): OwnBrewer? {
    val brewers = brewersFor(method)
    return brewers.find { it.brewer.id == chosen }
        ?: brews
            .filter { it.methodId == method.id }
            .firstNotNullOfOrNull { brew -> brewers.find { it.brewer.id == brew.brewerId } }
        ?: brewers.firstOrNull()
}

private fun Home.recommend(
    bag: BagOverview,
    method: Method,
    grinder: OwnGrinder?,
    brewer: OwnBrewer?,
): Recommendation {
    val beanId = bag.bean.bean.id
    val recipe = recipeFor(beanId, method, brewer)
    val isTempUnknown = brewer?.model?.tempControl == TempControl.None
    return Recommendation(
        bag = bag,
        method = method,
        recipe = recipe,
        waterTempC = recipe?.waterTempC?.takeUnless { isTempUnknown },
        grinder = grinder,
        grind = grinder?.let { startingGrind(it, beanId, method.id, recipe) },
        brewer = brewer,
    )
}

private fun Home.recipeFor(beanId: BeanId, method: Method, brewer: OwnBrewer?): Recipe? =
    recipes
        .filter { it.methodId == method.id }
        .filter { it.beanId == null || it.beanId == beanId }
        .filter { it.brewerId == null || it.brewerId == brewer?.model?.id }
        .maxWithOrNull(
            compareBy(
                { it.beanId != null },
                { it.brewerId != null },
                { !it.isBuiltIn },
                { it.updatedAt },
            )
        )

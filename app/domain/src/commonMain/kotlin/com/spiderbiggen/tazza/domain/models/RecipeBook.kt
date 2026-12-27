package com.spiderbiggen.tazza.domain.models

/**
 * The recipes with all that they can be for. [ownMethods] are those of [methods] that the user
 * added, and [openBeans] those of [beans] that they have an open bag of. [brewers] are all models.
 */
data class RecipeBook(
    val recipes: List<Recipe>,
    val methods: List<Method>,
    val ownMethods: Set<MethodId>,
    val beans: List<Bean>,
    val openBeans: Set<BeanId>,
    val gear: Gear,
    val brewers: List<BrewerModel>,
) {
    /** The grinder models that the user has. */
    val grinders: List<GrinderModel>
        get() = gear.grinders.map { it.model }.distinctBy { it.id }

    /** The beans to choose from for a recipe, with the one that was [chosen] before. */
    fun beanChoices(chosen: BeanId?): List<Bean> = beans.filter {
        it.id in openBeans || it.id == chosen
    }

    /** The brewers to choose from for a recipe with [method], with the one [chosen] before. */
    fun brewerChoices(method: Method, chosen: BrewerModelId?): List<BrewerModel> {
        val own = gear.brewers.map { it.model.id }.toSet()
        return brewers
            .filter { it.category == method.category }
            .filter { it.id in own || it.id == chosen }
    }
}

package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.usecases.RecipeBook

/** The recipes of [sampleHome], and one of the user's own for a bean and a brewer. */
internal val sampleBook: RecipeBook = run {
    val own =
        sampleHome.recipes
            .first()
            .copy(
                id = RecipeId("own"),
                name = "Kitchen espresso",
                isBuiltIn = false,
                beanId = openBag.beanId,
                brewerId = bambinoPlus.id,
                waterTempC = null,
                tempNote = "Machine default",
            )
    RecipeBook(
        recipes = listOf(own) + sampleHome.recipes,
        methods = sampleHome.methods,
        ownMethods = setOf(sampleHome.methods.last().id),
        beans = sampleBeans.map { it.bean },
        openBeans = setOf(openBag.beanId),
        gear = sampleGear,
        brewers = sampleGear.brewers.map { it.model },
    )
}

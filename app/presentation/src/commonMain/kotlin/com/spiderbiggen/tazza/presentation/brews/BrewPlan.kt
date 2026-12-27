package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Recommendation
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlinx.serialization.Serializable

/**
 * What the user is going to brew, as Home showed it. It is part of the navigation keys, so it is
 * saved with them. [targetG] is the drink out for espresso and the water in for other methods.
 * [timeS] is how long it took, once that is known.
 */
@Serializable
internal data class BrewPlan(
    val methodId: MethodId,
    val recipeId: RecipeId? = null,
    val recipeName: String? = null,
    val grinderId: UserGrinderId? = null,
    val main: Double? = null,
    val fine: Double? = null,
    val doseG: Double? = null,
    val targetG: Double? = null,
    val waterTempC: Double? = null,
    val timeS: Double? = null,
    val brewerId: UserBrewerId? = null,
) {
    val grind: GrindSetting?
        get() = main?.let { GrindSetting(it, fine) }
}

/** The plan to brew this. */
internal fun Recommendation.toPlan() =
    BrewPlan(
        methodId = method.id,
        recipeId = recipe?.id,
        recipeName = recipe?.name,
        grinderId = grinder?.grinder?.id,
        main = grind?.setting?.main,
        fine = grind?.setting?.fine,
        doseG = recipe?.doseG,
        targetG = recipe?.targetG,
        waterTempC = waterTempC,
        brewerId = brewer?.brewer?.id,
    )

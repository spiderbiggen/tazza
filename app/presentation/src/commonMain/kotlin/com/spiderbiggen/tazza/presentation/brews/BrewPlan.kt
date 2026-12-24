package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import kotlinx.serialization.Serializable

/**
 * What the user is going to brew, as Home showed it. It is part of the navigation keys, so it is
 * saved with them. [targetG] is the drink out for espresso and the water in for other methods.
 * [timeS] is how long it took, once that is known.
 */
@Serializable
internal data class BrewPlan(
    val methodId: String,
    val recipeId: String? = null,
    val recipeName: String? = null,
    val grinderId: String? = null,
    val main: Double? = null,
    val fine: Double? = null,
    val doseG: Double? = null,
    val targetG: Double? = null,
    val waterTempC: Double? = null,
    val timeS: Double? = null,
    val brewerId: String? = null,
) {
    val grind: GrindSetting?
        get() = main?.let { GrindSetting(it, fine) }
}

/** The plan to brew this. */
internal fun Recommendation.toPlan() =
    BrewPlan(
        methodId = method.id.value,
        recipeId = recipe?.id?.value,
        recipeName = recipe?.name,
        grinderId = grinder?.grinder?.id?.value,
        main = grind?.setting?.main,
        fine = grind?.setting?.fine,
        doseG = recipe?.doseG,
        targetG = recipe?.targetG,
        waterTempC = waterTempC,
        brewerId = brewer?.brewer?.id?.value,
    )

package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.RecipeStep
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.domain.usecases.Home
import com.spiderbiggen.tazza.domain.usecases.RecentBrew
import com.spiderbiggen.tazza.domain.usecases.recommend
import com.spiderbiggen.tazza.presentation.timer.TimerSetup
import com.spiderbiggen.tazza.presentation.timer.toTimerSetup
import kotlin.time.Instant

internal val espressoMethod = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)

internal val pourOverMethod = Method(MethodId("pour"), "Pour-over", MethodCategory.Filter)

private val espressoRecipe =
    Recipe(
        id = RecipeId("classic"),
        name = "Classic espresso",
        methodId = espressoMethod.id,
        doseG = 18.0,
        targetG = 36.0,
        updatedAt = Instant.parse("2026-12-01T08:00:00Z"),
        isBuiltIn = true,
        waterTempC = 93.0,
        timeS = 28.0,
    )

private val pourOverRecipe =
    espressoRecipe.copy(
        id = RecipeId("everyday"),
        name = "Everyday pour-over",
        methodId = pourOverMethod.id,
        doseG = 15.0,
        targetG = 250.0,
        waterTempC = 94.0,
        timeS = 165.0,
        restDays = 21..40,
        grindRanges = listOf(GrindRange(aliasedModel.id, 38.0, 46.0)),
        steps =
            listOf(
                RecipeStep(StepType.Bloom, 0.0, 45.0, "Wet all grounds, swirl"),
                RecipeStep(StepType.Pour, 40.0, 150.0, "Slow spiral from the centre out"),
                RecipeStep(StepType.Pour, 85.0, 250.0),
                RecipeStep(StepType.Wait, 130.0, note = "Let it drain"),
            ),
    )

/** The last brew with the first bag was a sour espresso at 14 on the kitchen grinder. */
internal val sampleHome: Home = run {
    val brew =
        fullBrew.copy(
            grinderId = sampleGear.grinders.first().grinder.id,
            grind = finerNudge.last,
            bagId = openBag.id,
        )
    Home(
        bags = sampleBags.open,
        methods =
            listOf(
                espressoMethod,
                pourOverMethod,
                Method(MethodId("moka"), "Moka pot", MethodCategory.Other),
            ),
        gear = sampleGear,
        recent = listOf(RecentBrew(brew, completeBean.name, espressoMethod.name)),
        brews = listOf(brew),
        recipes = listOf(espressoRecipe, pourOverRecipe),
    )
}

/** The timer for the pour-over of [sampleHome]. */
internal val sampleSetup: TimerSetup =
    checkNotNull(sampleHome.recommend(methodId = pourOverMethod.id)).toTimerSetup()

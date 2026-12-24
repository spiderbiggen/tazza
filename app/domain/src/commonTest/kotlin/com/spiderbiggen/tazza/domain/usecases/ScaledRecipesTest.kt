package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.RecipeStep
import com.spiderbiggen.tazza.domain.models.StepType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ScaledRecipesTest {
    private val recipe =
        Recipe(
            RecipeId("r"),
            "Pour-over",
            MethodId("pour"),
            doseG = 15.0,
            targetG = 250.0,
            updatedAt = Instant.parse("2026-12-01T08:00:00Z"),
            waterTempC = 94.0,
            timeS = 165.0,
            steps =
                listOf(
                    RecipeStep(StepType.Pour, 0.0, 150.0),
                    RecipeStep(StepType.Wait, 130.0),
                ),
        )

    @Test
    fun `given a recipe when scaled then only its weights change`() {
        val expected =
            recipe.copy(
                doseG = 18.0,
                targetG = 300.0,
                steps = listOf(recipe.steps[0].copy(toG = 180.0), recipe.steps[1]),
            )

        assertEquals(expected, recipe.scaledTo(18.0))
        assertEquals(recipe, recipe.scaledTo(15.0))
    }

    @Test
    fun `given a weight that does not come out even when scaled then it is in tenths`() {
        val scaled = recipe.scaledTo(16.0)

        assertEquals(266.7, scaled.targetG)
        assertEquals(160.0, scaled.steps.first().toG)
    }
}

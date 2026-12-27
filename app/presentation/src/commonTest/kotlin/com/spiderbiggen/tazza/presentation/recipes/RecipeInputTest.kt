package com.spiderbiggen.tazza.presentation.recipes

import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.presentation.preview.sampleBook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.serialization.json.Json

class RecipeInputTest {
    private val now = Instant.parse("2026-12-24T08:00:00Z")
    private val pourOver = sampleBook.recipes.last()

    private fun RecipeInput.recipe() = toRecipe(RecipeId("new"), sampleBook, now)

    private fun typed(vararg texts: Pair<RecipeField, String>) =
        pourOver.toInput().let { it.copy(texts = it.texts + texts) }

    @Test
    fun `given input with typed ids when kept as JSON then ids are plain text and it comes back`() {
        val input =
            pourOver.toInput().copy(ranges = mapOf(GrinderModelId("g") to RangeInput("5", "9")))

        val json = Json.encodeToString(input)

        assertTrue(""""ranges":{"g":{"min":"5","max":"9"}}""" in json)
        assertTrue(""""methodId":"${pourOver.methodId.value}"""" in json)
        assertEquals(input, Json.decodeFromString<RecipeInput>(json))
    }

    @Test
    fun `given recipes when nothing is changed then all values are kept`() {
        val foreign = GrindRange(GrinderModelId("not mine"), 5.0, 9.0)
        val recipes = sampleBook.recipes.map { it.copy(grindRanges = it.grindRanges + foreign) }

        assertEquals(
            recipes.map { it.copy(updatedAt = now, isBuiltIn = false) },
            recipes.map { it.toInput().toRecipe(it.id, sampleBook, now) },
        )
    }

    @Test
    fun `given a value that is missing or wrong when typed then there is no recipe`() {
        listOf(
                typed(RecipeField.Name to " "),
                typed(RecipeField.Dose to "0"),
                typed(RecipeField.Target to ""),
                typed(RecipeField.Time to "x"),
                typed(RecipeField.Temperature to "101"),
                typed(RecipeField.RestFrom to "41"),
                typed(RecipeField.RestTo to ""),
                typed(RecipeField.RestTo to "x"),
                pourOver.toInput().copy(methodId = null),
                pourOver.toInput().copy(methodId = MethodId("deleted")),
                pourOver.toInput().copy(steps = listOf(StepInput(StepType.Pour))),
                pourOver.toInput().copy(steps = listOf(StepInput(StepType.Pour, "0", "0"))),
            )
            .forEach { assertNull(it.recipe(), "$it") }
        assertNotNull(
            typed(RecipeField.RestFrom to "", RecipeField.RestTo to "", RecipeField.Time to "")
                .recipe()
        )
    }

    @Test
    fun `given a range when it is not on the dial or not in order then there is no recipe`() {
        val model = sampleBook.grinders.first()
        listOf(RangeInput("10"), RangeInput("20", "10"), RangeInput("10", "10000")).forEach {
            val input = pourOver.toInput().copy(ranges = mapOf(model.id to it))
            assertNull(input.recipe(), "$it")
        }
    }

    @Test
    fun `given steps in another order when saved then they are in order of time`() {
        val steps = listOf("90", "0", "60").map { StepInput(StepType.Pour, it) }

        val recipe = pourOver.toInput().copy(steps = steps).recipe()

        assertEquals(listOf(0.0, 60.0, 90.0), recipe?.steps?.map { it.atS })
    }

    @Test
    fun `given an own method when the recipe was shared then it no longer is`() {
        val shared = pourOver.toInput().copy(isPublic = true)
        assertEquals(true, shared.recipe()?.isPublic)

        val own = shared.copy(methodId = sampleBook.ownMethods.first())

        assertEquals(false, own.recipe()?.isPublic)
    }
}

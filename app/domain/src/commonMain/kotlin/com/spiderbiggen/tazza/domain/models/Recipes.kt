package com.spiderbiggen.tazza.domain.models

import kotlin.time.Instant

/** What to do in a [RecipeStep]. */
enum class StepType {
    Bloom,
    Pour,
    Wait,
    Stir,
    Press,
    PreInfuse,
    Extract,
    Stop,
}

/** A step that starts [atS] seconds into the brew, after which the scale shows [toG]. */
data class RecipeStep(
    val type: StepType,
    val atS: Double,
    val toG: Double? = null,
    val note: String? = null,
)

/** The settings to start in on a grinder model, on its main dial. */
data class GrindRange(val grinderId: GrinderModelId, val min: Double, val max: Double)

/**
 * How to brew. [targetG] is the drink out for espresso and the water in for other methods. [beanId]
 * and [brewerId] are set when it was made for one bean or brewer model. [restDays] are the days
 * after the roast that the coffee is at its best with it. Anyone can read one that [isPublic].
 */
data class Recipe(
    val id: RecipeId,
    val name: String,
    val methodId: MethodId,
    val doseG: Double,
    val targetG: Double,
    val updatedAt: Instant,
    val isBuiltIn: Boolean = false,
    val beanId: BeanId? = null,
    val brewerId: BrewerModelId? = null,
    val waterTempC: Double? = null,
    val tempNote: String? = null,
    val timeS: Double? = null,
    val restDays: IntRange? = null,
    val steps: List<RecipeStep> = emptyList(),
    val grindRanges: List<GrindRange> = emptyList(),
    val notes: String? = null,
    val isPublic: Boolean = false,
)

/**
 * The setting the user normally uses for a method on a grinder, and how far some beans are from it,
 * counted on the dial that a nudge moves. It means nothing once the grinder is calibrated after
 * [setAt].
 */
data class GrindReference(
    val methodId: MethodId,
    val grind: GrindSetting,
    val setAt: Instant,
    val beanOffsets: Map<BeanId, Double> = emptyMap(),
)

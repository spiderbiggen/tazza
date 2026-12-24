package com.spiderbiggen.tazza.presentation.timer

import com.spiderbiggen.tazza.domain.models.RecipeStep
import com.spiderbiggen.tazza.domain.models.StepType
import kotlinx.serialization.Serializable

/** A step of a recipe, in a form that can be saved. See [RecipeStep]. */
@Serializable
internal data class TimerStep(
    val type: StepType,
    val atS: Double,
    val toG: Double? = null,
    val note: String? = null,
)

internal fun RecipeStep.toTimerStep() = TimerStep(type, atS, toG, note)

/** The position of the step to do at [elapsedS], or -1 before the first one. */
internal fun List<TimerStep>.currentIndex(elapsedS: Double): Int = indexOfLast {
    it.atS <= elapsedS
}

/**
 * What the scale should show at [elapsedS]. It rises to the weight of a step over its first
 * seconds. Null when no step so far has a weight.
 */
internal fun List<TimerStep>.weightAt(elapsedS: Double): Double? {
    val index = currentIndex(elapsedS)
    val done = take(index + 1)
    val target = done.lastOrNull { it.toG != null } ?: return null
    val before = done.takeWhile { it !== target }.lastOrNull { it.toG != null }?.toG ?: 0.0
    val end = getOrNull(done.indexOf(target) + 1)?.atS ?: Double.MAX_VALUE
    val span = (end - target.atS).coerceIn(1.0, POUR_S)
    val part = ((elapsedS - target.atS) / span).coerceIn(0.0, 1.0)
    return before + ((target.toG ?: before) - before) * part
}

/** How long a pour is taken to last, when there is that much time until the next step. */
private const val POUR_S = 15.0

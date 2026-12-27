package com.spiderbiggen.tazza.presentation.brews

import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderStart
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.components.commaSeparated
import com.spiderbiggen.tazza.presentation.components.trimmedOrNull
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/**
 * What the user entered, as typed. It is saved as a whole, so it survives the system ending the
 * app.
 *
 * [isStarted] tells that the starting values are filled in, so they never overwrite the user's.
 * [attempt] is set by the first attempt to save, or by the brew that is corrected. [newGrinderId]
 * is the id of the grinder the user went to add, until the form knows whether they did. [recipeId]
 * is the recipe they started from.
 */
@Serializable
internal data class LogBrewForm(
    val grinderId: UserGrinderId? = null,
    val main: String = "",
    val fine: String = "",
    val dose: String = "",
    val yield: String = "",
    val time: String = "",
    val rating: BrewRating? = null,
    val score: Int? = null,
    val tasteTags: String = "",
    val notes: String = "",
    val isStarted: Boolean = false,
    val attempt: SaveAttempt? = null,
    val newGrinderId: UserGrinderId? = null,
    val bagId: BagId? = null,
    val methodId: MethodId? = null,
    val brewerId: UserBrewerId? = null,
    val water: String = "",
    val temperature: String = "",
    val recipeId: RecipeId? = null,
    val recipeName: String? = null,
)

/** Identifies the brew on every attempt to save it, so that a repeat replaces the first. */
@Serializable internal data class SaveAttempt(val id: BrewId, val brewedAt: Instant)

/** The chosen grinder, or null when none is chosen or it is no longer the user's. */
internal fun LogBrewForm.grinder(start: BrewStart): GrinderStart? =
    method(start).grinders.find { it.id == grinderId }

/**
 * Fills in the values to start with, those of [plan] if there is one, unless it was done before.
 */
internal fun LogBrewForm.startedFrom(start: BrewStart, plan: BrewPlan? = null): LogBrewForm {
    if (isStarted) return this
    val method = method(start)
    val started =
        copy(
            bagId = start.selectedBag,
            methodId = method.method.id,
            brewerId = method.selectedBrewer,
            isStarted = true,
        )
    val grinder = method.grinders.find { it.id == method.selectedGrinder }
    return when {
        plan != null -> started.withPlan(plan, start)
        grinder != null -> started.withGrinder(grinder, previous = null)
        else -> started
    }
}

/**
 * Chooses [grinder] with its last grind setting, because the setting of the [previous] one means
 * nothing on it. A dose the user typed is kept.
 */
internal fun LogBrewForm.withGrinder(grinder: GrinderStart, previous: GrinderStart?): LogBrewForm {
    if (grinder.id == previous?.id) return this
    val isDoseUntouched = dose == previous?.doseG.toText()
    return copy(
            grinderId = grinder.id,
            dose = if (isDoseUntouched) grinder.doseG.toText() else dose,
        )
        .withGrind(grinder.grind)
}

/** Chooses the grinder the user went to add, if they did. */
internal fun LogBrewForm.withAddedGrinder(start: BrewStart): LogBrewForm {
    val added = method(start).grinders.find { it.id == newGrinderId }
    val form = if (added == null) this else withGrinder(added, previous = grinder(start))
    return form.copy(newGrinderId = null)
}

/** Fills in [grind], or clears the dials when there is none. */
internal fun LogBrewForm.withGrind(grind: GrindSetting?): LogBrewForm =
    copy(main = grind?.main.toText(), fine = grind?.fine.toText())

/** The typed value when it is inside [range]. */
internal fun parseSetting(text: String, range: DialRange): Double? =
    parseNumber(text)?.takeIf { it in range }

/** Whether an optional temperature is left out or one that water can have. */
internal fun isOptionalTemperature(text: String): Boolean =
    text.isBlank() || parseAmount(text)?.let { it <= BOILING } == true

private const val BOILING = 100.0

/** Whether an optional amount is left out or valid. */
internal fun isOptionalAmount(text: String): Boolean = text.isBlank() || parseAmount(text) != null

/**
 * The setting that was typed. That of a deleted grinder is fixed, because its dials are unknown.
 */
private fun LogBrewForm.grind(start: BrewStart, grinder: GrinderStart): GrindSetting? = nullable {
    if (grinder.id == start.deleted.grinder) return@nullable grinder.grind.bind()
    val main = parseSetting(main, grinder.main).bind()
    GrindSetting(main, grinder.fine?.let { parseSetting(fine, it).bind() })
}

internal fun LogBrewForm.canSave(start: BrewStart): Boolean =
    grinder(start)?.let { grind(start, it) } != null &&
        parseAmount(dose) != null &&
        (if (method(start).isEspresso) isOptionalAmount(yield) else isOptionalAmount(water)) &&
        (!hasTemperature(method(start)) || isOptionalTemperature(temperature)) &&
        isOptionalAmount(time)

/** The brew to store, or null while the form cannot be saved. */
internal fun LogBrewForm.toBrew(
    beanId: BeanId,
    start: BrewStart,
    attempt: SaveAttempt,
): Brew? = nullable {
    ensure(canSave(start))
    val grinder = grinder(start).bind()
    val method = method(start)
    Brew(
        id = attempt.id,
        brewedAt = attempt.brewedAt,
        beanId = beanId,
        grinderId = grinder.id,
        methodId = method.method.id,
        grind = grind(start, grinder).bind(),
        doseG = parseAmount(dose).bind(),
        yieldG = parseAmount(yield).takeIf { method.isEspresso },
        timeS = parseAmount(time),
        rating = rating,
        score = score,
        tasteTags = tasteTags.commaSeparated(),
        notes = notes.trimmedOrNull(),
        bagId = start.bags.find { it.id == bagId }?.id,
        waterG = parseAmount(water).takeUnless { method.isEspresso },
        waterTempC = parseAmount(temperature).takeIf { hasTemperature(method) },
        brewerId = brewer(method)?.brewer?.id,
        recipeId = recipeId,
    )
}

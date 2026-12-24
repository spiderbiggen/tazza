package com.spiderbiggen.tazza.presentation.brews

import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.usecases.EspressoStart
import com.spiderbiggen.tazza.domain.usecases.GrinderStart
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/**
 * What the user entered, as typed. It is saved as a whole, so it survives the system ending the
 * app.
 *
 * [isStarted] tells that the starting values are filled in, so they never overwrite the user's.
 * [attempt] is set by the first attempt to save. [newGrinderId] is the id of the grinder the user
 * went to add, until the form knows whether they did.
 */
@Serializable
internal data class LogBrewForm(
    val grinderId: String? = null,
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
    val newGrinderId: String? = null,
    val bagId: String? = null,
)

/** Identifies the brew on every attempt to save it, so that a repeat replaces the first. */
@Serializable internal data class SaveAttempt(val id: String, val brewedAt: Instant)

/** The chosen grinder, or null when none is chosen or it is no longer the user's. */
internal fun LogBrewForm.grinder(start: EspressoStart): GrinderStart? =
    start.grinders.find { it.id.value == grinderId }

/** Fills in the starting values, unless that was done before. */
internal fun LogBrewForm.startedFrom(start: EspressoStart): LogBrewForm {
    if (isStarted) return this
    val started = copy(bagId = start.selectedBag?.value, isStarted = true)
    val grinder = start.grinders.find { it.id == start.selectedGrinder }
    return if (grinder == null) started else started.withGrinder(grinder, previous = null)
}

/**
 * Chooses [grinder] with its last grind setting, because the setting of the [previous] one means
 * nothing on it. A dose the user typed is kept.
 */
internal fun LogBrewForm.withGrinder(grinder: GrinderStart, previous: GrinderStart?): LogBrewForm {
    if (grinder.id == previous?.id) return this
    val isDoseUntouched = dose == previous?.doseG.toText()
    return copy(
            grinderId = grinder.id.value,
            dose = if (isDoseUntouched) grinder.doseG.toText() else dose,
        )
        .withGrind(grinder.grind)
}

/** Chooses the grinder the user went to add, if they did. */
internal fun LogBrewForm.withAddedGrinder(start: EspressoStart): LogBrewForm {
    val added = start.grinders.find { it.id.value == newGrinderId }
    val form = if (added == null) this else withGrinder(added, previous = grinder(start))
    return form.copy(newGrinderId = null)
}

/** Fills in [grind], or clears the dials when there is none. */
internal fun LogBrewForm.withGrind(grind: GrindSetting?): LogBrewForm =
    copy(main = grind?.main.toText(), fine = grind?.fine.toText())

/** The typed value when it is inside [range]. */
internal fun parseSetting(text: String, range: DialRange): Double? =
    parseNumber(text)?.takeIf { it in range }

/** Whether an optional amount is left out or valid. */
internal fun isOptionalAmount(text: String): Boolean = text.isBlank() || parseAmount(text) != null

private fun LogBrewForm.grind(grinder: GrinderStart): GrindSetting? = nullable {
    val main = parseSetting(main, grinder.main).bind()
    GrindSetting(main, grinder.fine?.let { parseSetting(fine, it).bind() })
}

internal fun LogBrewForm.canSave(start: EspressoStart): Boolean =
    grinder(start)?.let(::grind) != null &&
        parseAmount(dose) != null &&
        isOptionalAmount(yield) &&
        isOptionalAmount(time)

/** The brew to store, or null while the form cannot be saved. */
internal fun LogBrewForm.toBrew(
    beanId: BeanId,
    start: EspressoStart,
    attempt: SaveAttempt,
): Brew? = nullable {
    ensure(canSave(start))
    val grinder = grinder(start).bind()
    Brew(
        id = BrewId(attempt.id),
        brewedAt = attempt.brewedAt,
        beanId = beanId,
        grinderId = grinder.id,
        methodId = start.methodId,
        grind = grind(grinder).bind(),
        doseG = parseAmount(dose).bind(),
        yieldG = parseAmount(yield),
        timeS = parseAmount(time),
        rating = rating,
        score = score,
        tasteTags = tasteTags.split(',').map(String::trim).filter(String::isNotEmpty),
        notes = notes.trim().ifEmpty { null },
        bagId = start.bags.find { it.id.value == bagId }?.id,
    )
}

private fun Double?.toText(): String = this?.let(::formatNumber).orEmpty()

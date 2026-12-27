package com.spiderbiggen.tazza.presentation.recipes

import arrow.core.raise.Raise
import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.RecipeStep
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.presentation.brews.isOptionalAmount
import com.spiderbiggen.tazza.presentation.brews.isOptionalTemperature
import com.spiderbiggen.tazza.presentation.brews.parseAmount
import com.spiderbiggen.tazza.presentation.brews.parseNumber
import com.spiderbiggen.tazza.presentation.brews.parseSetting
import com.spiderbiggen.tazza.presentation.brews.toText
import com.spiderbiggen.tazza.presentation.components.trimmedOrNull
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/** A text field of the recipe form. */
@Serializable
internal enum class RecipeField {
    Name,
    Dose,
    Target,
    Time,
    Temperature,
    TempNote,
    RestFrom,
    RestTo,
    Notes,
}

/** What is typed for a step. */
@Serializable
internal data class StepInput(
    val type: StepType,
    val at: String = "",
    val to: String = "",
    val note: String = "",
)

/** What is typed for the range of a grinder. */
@Serializable internal data class RangeInput(val min: String = "", val max: String = "")

/** What the user entered in the recipe form, as typed. The [ranges] go by the id of the model. */
@Serializable
internal data class RecipeInput(
    val texts: Map<RecipeField, String> = emptyMap(),
    val methodId: MethodId? = null,
    val beanId: BeanId? = null,
    val brewerId: BrewerModelId? = null,
    val steps: List<StepInput> = emptyList(),
    val ranges: Map<GrinderModelId, RangeInput> = emptyMap(),
    val isPublic: Boolean = false,
) {
    operator fun get(field: RecipeField): String = texts[field].orEmpty().trim()
}

/** The values of this recipe, to correct them or to start another with. */
internal fun Recipe.toInput() =
    RecipeInput(
        texts =
            mapOf(
                RecipeField.Name to name,
                RecipeField.Dose to doseG.toText(),
                RecipeField.Target to targetG.toText(),
                RecipeField.Time to timeS.toText(),
                RecipeField.Temperature to waterTempC.toText(),
                RecipeField.TempNote to tempNote.orEmpty(),
                RecipeField.RestFrom to restDays?.first?.toString().orEmpty(),
                RecipeField.RestTo to restDays?.last?.toString().orEmpty(),
                RecipeField.Notes to notes.orEmpty(),
            ),
        methodId = methodId,
        beanId = beanId,
        brewerId = brewerId,
        steps =
            steps.map { StepInput(it.type, it.atS.toText(), it.toG.toText(), it.note.orEmpty()) },
        ranges =
            grindRanges.associate {
                it.grinderId to RangeInput(it.min.toText(), it.max.toText())
            },
        isPublic = isPublic,
    )

/** The chosen method. */
internal fun RecipeInput.method(book: RecipeBook): Method? = book.methods.find { it.id == methodId }

/** Whether there is a temperature to enter. Some brewers do not tell theirs. */
internal fun RecipeInput.hasTemperature(book: RecipeBook): Boolean =
    book.brewers.find { it.id == brewerId }?.tempControl != TempControl.None

/** Whether the recipe can be shared: others cannot see an own method. */
internal fun RecipeInput.canShare(book: RecipeBook): Boolean =
    method(book)?.let { it.id !in book.ownMethods } == true

/** The recipe with this [id] that was entered, or null when something is missing or wrong. */
internal fun RecipeInput.toRecipe(id: RecipeId, book: RecipeBook, now: Instant): Recipe? =
    nullable {
        val input = this@toRecipe
        val hasTemperature = hasTemperature(book)
        ensure(isOptionalAmount(input[RecipeField.Time]))
        ensure(!hasTemperature || isOptionalTemperature(input[RecipeField.Temperature]))
        Recipe(
            id = id,
            name = ensureNotNull(optional(RecipeField.Name)),
            methodId = ensureNotNull(input.method(book)).id,
            doseG = ensureNotNull(parseAmount(input[RecipeField.Dose])),
            targetG = ensureNotNull(parseAmount(input[RecipeField.Target])),
            updatedAt = now,
            beanId = beanId,
            brewerId = brewerId,
            waterTempC = if (hasTemperature) parseAmount(input[RecipeField.Temperature]) else null,
            tempNote = optional(RecipeField.TempNote),
            timeS = parseAmount(input[RecipeField.Time]),
            restDays = restDays(input),
            steps = steps.map { ensureNotNull(it.toStep()) }.sortedBy { it.atS },
            grindRanges = ranges.mapNotNull { (model, range) -> grindRange(model, range, book) },
            notes = optional(RecipeField.Notes),
            isPublic = isPublic && canShare(book),
        )
    }

private fun RecipeInput.optional(field: RecipeField): String? = this[field].ifEmpty { null }

/** Both days or none of them, and in order. */
private fun Raise<Nothing?>.restDays(input: RecipeInput): IntRange? {
    val from = input[RecipeField.RestFrom]
    val to = input[RecipeField.RestTo]
    if (from.isEmpty() && to.isEmpty()) return null
    val days = parseDay(from)..parseDay(to)
    if (days.isEmpty()) raise(null)
    return days
}

private fun Raise<Nothing?>.parseDay(text: String): Int =
    text.toIntOrNull()?.takeIf { it >= 0 } ?: raise(null)

/** Null when a value is missing or wrong. */
internal fun StepInput.toStep(): RecipeStep? {
    val start = parseNumber(at)
    return if (start == null || !isOptionalAmount(to)) null
    else RecipeStep(type, start, parseAmount(to), note.trimmedOrNull())
}

private fun Raise<Nothing?>.grindRange(
    model: GrinderModelId,
    range: RangeInput,
    book: RecipeBook,
): GrindRange? {
    if (range == RangeInput()) return null
    val grinder = book.grinders.find { it.id == model }
    if (!range.isValidFor(grinder)) raise(null)
    val min = parseNumber(range.min) ?: raise(null)
    val max = parseNumber(range.max) ?: raise(null)
    return GrindRange(model, min, max)
}

/** Whether both settings are on the dial of [grinder] and in order, or both left out. */
internal fun RangeInput.isValidFor(grinder: GrinderModel?): Boolean {
    if (this == RangeInput() || grinder == null) return true
    val lowest = parseSetting(min, grinder.main)
    val highest = parseSetting(max, grinder.main)
    return lowest != null && highest != null && lowest <= highest
}

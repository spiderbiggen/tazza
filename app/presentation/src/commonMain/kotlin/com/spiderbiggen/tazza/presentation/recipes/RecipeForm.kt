package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.models.StepType

/** The fields of a step, starting with [input]. */
@Stable
internal class StepFields(input: StepInput) {
    var type by mutableStateOf(input.type)
    val at = TextFieldState(input.at)
    val to = TextFieldState(input.to)
    val note = TextFieldState(input.note)

    val input: StepInput
        get() = StepInput(type, at.text.toString(), to.text.toString(), note.text.toString())
}

/** The fields for the range of a grinder, starting with [input]. */
@Stable
internal class RangeFields(input: RangeInput) {
    val min = TextFieldState(input.min)
    val max = TextFieldState(input.max)

    val input: RangeInput
        get() = RangeInput(min.text.trim().toString(), max.text.trim().toString())
}

/** The fields of a recipe, starting with [start], and what the [book] has to choose from. */
@Stable
internal class RecipeForm(book: RecipeBook, private val start: RecipeInput) {
    /** It can be replaced by a newer one while the fields stay as they are. */
    var book by mutableStateOf(book)

    private val texts =
        RecipeField.entries.associateWith { TextFieldState(start.texts[it].orEmpty()) }

    private var choices by mutableStateOf(start)

    val steps = start.steps.map(::StepFields).toMutableStateList()

    /** By the id of the model, also of grinders that the user does not have. */
    private val ranges by derivedStateOf {
        val models = (this.book.grinders.map { it.id } + start.ranges.keys).distinct()
        models.associateWith(::fieldsFor)
    }
    private val rangeFields = mutableMapOf<GrinderModelId, RangeFields>()

    private fun fieldsFor(model: GrinderModelId) =
        rangeFields.getOrPut(model) { RangeFields(start.ranges[model] ?: RangeInput()) }

    /** All that is entered now. */
    val input: RecipeInput
        get() =
            choices.copy(
                texts = texts.mapValues { it.value.text.toString() },
                steps = steps.map { it.input },
                ranges = ranges.mapValues { it.value.input }.filterValues { it != RangeInput() },
            )

    /** The bean and brewer that the recipe was for at first, which stay among the choices. */
    val firstBean = start.beanId
    val firstBrewer = start.brewerId

    operator fun get(field: RecipeField): TextFieldState = texts.getValue(field)

    fun range(model: GrinderModelId): RangeFields = fieldsFor(model)

    /** Chooses [method]. A brewer that does not go with it is left out. */
    fun chooseMethod(method: Method) {
        val brewer = book.brewers.find { it.id == choices.brewerId }
        choices =
            choices.copy(
                methodId = method.id,
                brewerId = brewer?.takeIf { it.category == method.category }?.id,
            )
    }

    fun chooseBean(id: BeanId?) {
        choices = choices.copy(beanId = id)
    }

    fun chooseBrewer(id: BrewerModelId?) {
        choices = choices.copy(brewerId = id)
    }

    fun share(isPublic: Boolean) {
        choices = choices.copy(isPublic = isPublic)
    }

    /** Adds a step at the end. The first one starts with the brew. */
    fun addStep() {
        steps += StepFields(StepInput(StepType.Pour, at = if (steps.isEmpty()) "0" else ""))
    }
}

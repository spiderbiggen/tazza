package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.presentation.brews.isOptionalAmount
import com.spiderbiggen.tazza.presentation.brews.isOptionalTemperature
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.label_brewer
import com.spiderbiggen.tazza.presentation.resources.label_dose
import com.spiderbiggen.tazza.presentation.resources.label_method
import com.spiderbiggen.tazza.presentation.resources.label_name
import com.spiderbiggen.tazza.presentation.resources.label_notes
import com.spiderbiggen.tazza.presentation.resources.label_temperature
import com.spiderbiggen.tazza.presentation.resources.label_time
import com.spiderbiggen.tazza.presentation.resources.label_water
import com.spiderbiggen.tazza.presentation.resources.label_yield
import com.spiderbiggen.tazza.presentation.resources.recipe_any_bean
import com.spiderbiggen.tazza.presentation.resources.recipe_any_brewer
import com.spiderbiggen.tazza.presentation.resources.recipe_bean
import com.spiderbiggen.tazza.presentation.resources.recipe_rest
import com.spiderbiggen.tazza.presentation.resources.recipe_rest_from
import com.spiderbiggen.tazza.presentation.resources.recipe_rest_to
import com.spiderbiggen.tazza.presentation.resources.recipe_share
import com.spiderbiggen.tazza.presentation.resources.recipe_share_hint
import com.spiderbiggen.tazza.presentation.resources.recipe_temp_note
import com.spiderbiggen.tazza.presentation.resources.recipe_temp_note_hint
import com.spiderbiggen.tazza.presentation.resources.unit_celsius
import com.spiderbiggen.tazza.presentation.resources.unit_gram
import com.spiderbiggen.tazza.presentation.resources.unit_second
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The name, method, amounts and temperature. */
@Composable
internal fun BasicFields(form: RecipeForm, enabled: Boolean) {
    val input = form.input
    val method = input.method(form.book)
    val isEspresso = method?.category == MethodCategory.Espresso
    WordsField(form[RecipeField.Name], Res.string.label_name, enabled)
    Labelled(stringResource(Res.string.label_method)) {
        Options(form.book.methods, method, { it.name }, enabled) { form.chooseMethod(it) }
    }
    val gram = stringResource(Res.string.unit_gram)
    Halves { half ->
        NumberField(form[RecipeField.Dose], Res.string.label_dose, gram, enabled, half)
        val target = if (isEspresso) Res.string.label_yield else Res.string.label_water
        NumberField(form[RecipeField.Target], target, gram, enabled, half)
    }
    Halves { half ->
        val second = stringResource(Res.string.unit_second)
        NumberField(form[RecipeField.Time], Res.string.label_time, second, enabled, half)
        if (input.hasTemperature(form.book)) {
            NumberField(
                form[RecipeField.Temperature],
                Res.string.label_temperature,
                stringResource(Res.string.unit_celsius),
                enabled,
                half,
                isOptionalTemperature(input[RecipeField.Temperature]),
            )
        } else Column(half) {}
    }
    WordsField(
        form[RecipeField.TempNote],
        Res.string.recipe_temp_note,
        enabled,
        hint = stringResource(Res.string.recipe_temp_note_hint),
    )
}

/** The bean and brewer the recipe is for, and whether others can read it. */
@Composable
internal fun PurposeFields(form: RecipeForm, enabled: Boolean) {
    val input = form.input
    val beans = form.book.beanChoices(form.firstBean?.let(::BeanId))
    if (beans.isNotEmpty()) {
        val any = stringResource(Res.string.recipe_any_bean)
        Labelled(stringResource(Res.string.recipe_bean)) {
            Options(
                listOf(null) + beans,
                beans.find { it.id.value == input.beanId },
                { it?.name ?: any },
                enabled,
            ) {
                form.chooseBean(it?.id?.value)
            }
        }
    }
    val brewers =
        input
            .method(form.book)
            ?.let { form.book.brewerChoices(it, form.firstBrewer?.let(::BrewerModelId)) }
            .orEmpty()
    if (brewers.isNotEmpty()) {
        val any = stringResource(Res.string.recipe_any_brewer)
        Labelled(stringResource(Res.string.label_brewer)) {
            Options(
                listOf(null) + brewers,
                brewers.find { it.id.value == input.brewerId },
                { it?.fullName ?: any },
                enabled,
            ) {
                form.chooseBrewer(it?.id?.value)
            }
        }
    }
    if (input.canShare(form.book)) {
        Column {
            TazzaFilterChip(
                selected = input.isPublic,
                onClick = { form.share(!input.isPublic) },
                label = stringResource(Res.string.recipe_share),
                enabled = enabled,
            )
            Muted(stringResource(Res.string.recipe_share_hint))
        }
    }
}

/** The days after the roast that the coffee is at its best, and the notes. */
@Composable
internal fun RestAndNotes(form: RecipeForm, enabled: Boolean) {
    Labelled(stringResource(Res.string.recipe_rest)) {
        Halves { half ->
            val isDay = { text: String -> text.isEmpty() || text.toIntOrNull() != null }
            listOf(
                    RecipeField.RestFrom to Res.string.recipe_rest_from,
                    RecipeField.RestTo to Res.string.recipe_rest_to,
                )
                .forEach { (field, label) ->
                    NumberField(form[field], label, null, enabled, half, isDay(form.input[field]))
                }
        }
    }
    WordsField(form[RecipeField.Notes], Res.string.label_notes, enabled, isSingleLine = false)
}

/** Chips to choose one of [options] with. */
@Composable
internal fun <T> Options(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    enabled: Boolean,
    onChoose: (T) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        options.forEach {
            TazzaFilterChip(it == selected, { onChoose(it) }, label(it), enabled = enabled)
        }
    }
}

/** Two fields next to each other. */
@Composable
internal fun Halves(content: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md)) {
        content(Modifier.weight(1f))
    }
}

/** A field for a number. Without [isValid] it is for an amount. */
@Composable
internal fun NumberField(
    state: TextFieldState,
    label: StringResource,
    unit: String?,
    enabled: Boolean,
    modifier: Modifier,
    isValid: Boolean = isOptionalAmount(state.text.toString()),
) {
    TazzaTextField(
        state,
        stringResource(label),
        modifier,
        suffix = unit,
        isError = !isValid,
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

/** A field for words. */
@Composable
internal fun WordsField(
    state: TextFieldState,
    label: StringResource,
    enabled: Boolean,
    hint: String? = null,
    isSingleLine: Boolean = true,
) {
    TazzaTextField(
        state,
        stringResource(label),
        placeholder = hint,
        singleLine = isSingleLine,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

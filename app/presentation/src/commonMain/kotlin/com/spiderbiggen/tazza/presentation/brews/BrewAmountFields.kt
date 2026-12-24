package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.StatValue
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.domain.usecases.MethodStart
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brew_recipe
import com.spiderbiggen.tazza.presentation.resources.deleted_brewer
import com.spiderbiggen.tazza.presentation.resources.deleted_method
import com.spiderbiggen.tazza.presentation.resources.label_brewer
import com.spiderbiggen.tazza.presentation.resources.label_dose
import com.spiderbiggen.tazza.presentation.resources.label_method
import com.spiderbiggen.tazza.presentation.resources.label_ratio
import com.spiderbiggen.tazza.presentation.resources.label_temperature
import com.spiderbiggen.tazza.presentation.resources.label_time
import com.spiderbiggen.tazza.presentation.resources.label_water
import com.spiderbiggen.tazza.presentation.resources.label_yield
import com.spiderbiggen.tazza.presentation.resources.unit_celsius
import com.spiderbiggen.tazza.presentation.resources.unit_gram
import com.spiderbiggen.tazza.presentation.resources.unit_second
import org.jetbrains.compose.resources.stringResource

/** The choice of method, with the recipe the user started from, and of a brewer for it. */
@Composable
internal fun MethodFields(start: BrewStart, editor: FormEditor) {
    val chosen = editor.form.method(start)
    Labelled(stringResource(Res.string.label_method)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            start.methods.forEach { method ->
                TazzaFilterChip(
                    selected = method.method.id == chosen.method.id,
                    onClick = { editor.onEdit { it.withMethod(method, start) } },
                    label =
                        if (method.method.id == start.deleted.method)
                            stringResource(Res.string.deleted_method)
                        else method.method.name,
                    enabled = editor.enabled,
                )
            }
        }
        editor.form.recipeName?.let { Muted(stringResource(Res.string.brew_recipe, it)) }
    }
    if (chosen.brewers.isEmpty()) return
    Labelled(stringResource(Res.string.label_brewer)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            chosen.brewers.forEach { brewer ->
                val id = brewer.brewer.id.value
                val isChosen = id == editor.form.brewerId
                TazzaFilterChip(
                    selected = isChosen,
                    onClick = {
                        editor.onEdit { it.copy(brewerId = if (isChosen) null else id) }
                    },
                    label =
                        if (brewer.brewer.id == start.deleted.brewer)
                            stringResource(Res.string.deleted_brewer)
                        else brewer.name,
                    enabled = editor.enabled,
                )
            }
        }
    }
}

/** Dose, yield or water, time and temperature, with the ratio once it is known. */
@Composable
internal fun AmountFields(method: MethodStart, editor: FormEditor) {
    val gram = stringResource(Res.string.unit_gram)
    val second = stringResource(Res.string.unit_second)
    val texts = editor.texts
    val out = if (method.isEspresso) texts.yield else texts.water
    val outLabel = if (method.isEspresso) Res.string.label_yield else Res.string.label_water
    FieldRow {
        AmountField(texts.dose, stringResource(Res.string.label_dose), gram, editor, it)
        AmountField(out, stringResource(outLabel), gram, editor, it)
    }
    FieldRow {
        AmountField(texts.time, stringResource(Res.string.label_time), second, editor, it)
        val dose = parseAmount(editor.form.dose)
        val result = parseAmount(if (method.isEspresso) editor.form.yield else editor.form.water)
        Column(it) {
            if (dose != null && result != null) {
                StatValue(formatRatio(dose, result), stringResource(Res.string.label_ratio))
            }
        }
    }
    if (editor.form.hasTemperature(method)) {
        FieldRow {
            AmountField(
                texts.temperature,
                stringResource(Res.string.label_temperature),
                stringResource(Res.string.unit_celsius),
                editor,
                it,
                isValid = ::isOptionalTemperature,
            )
            Column(it) {}
        }
    }
}

/** Two halves next to each other. */
@Composable
private fun FieldRow(content: @Composable (Modifier) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(Modifier.weight(1f))
    }
}

@Composable
private fun AmountField(
    state: TextFieldState,
    label: String,
    unit: String,
    editor: FormEditor,
    modifier: Modifier,
    isValid: (String) -> Boolean = ::isOptionalAmount,
) {
    TazzaTextField(
        state = state,
        label = label,
        modifier = modifier,
        suffix = unit,
        isError = !isValid(state.text.toString()),
        enabled = editor.enabled,
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

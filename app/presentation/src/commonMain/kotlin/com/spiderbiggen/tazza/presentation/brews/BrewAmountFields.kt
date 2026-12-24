package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.spiderbiggen.tazza.design.components.StatValue
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.domain.usecases.MethodStart
import com.spiderbiggen.tazza.presentation.components.ChipRow
import com.spiderbiggen.tazza.presentation.components.Halves
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.NumberField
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
        ChipRow {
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
        ChipRow {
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
    Halves(Alignment.CenterVertically) {
        NumberField(texts.dose, Res.string.label_dose, gram, editor.enabled, it)
        NumberField(out, outLabel, gram, editor.enabled, it)
    }
    Halves(Alignment.CenterVertically) {
        NumberField(texts.time, Res.string.label_time, second, editor.enabled, it)
        val dose = parseAmount(editor.form.dose)
        val result = parseAmount(if (method.isEspresso) editor.form.yield else editor.form.water)
        Column(it) {
            if (dose != null && result != null) {
                StatValue(formatRatio(dose, result), stringResource(Res.string.label_ratio))
            }
        }
    }
    if (editor.form.hasTemperature(method)) {
        Halves(Alignment.CenterVertically) {
            NumberField(
                texts.temperature,
                Res.string.label_temperature,
                stringResource(Res.string.unit_celsius),
                editor.enabled,
                it,
                isValid = isOptionalTemperature(editor.texts.temperature.text.toString()),
            )
            Column(it) {}
        }
    }
}

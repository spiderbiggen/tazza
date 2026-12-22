package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RatingStarsInput
import com.spiderbiggen.tazza.design.components.StatValue
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaStepper
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.usecases.EspressoStart
import com.spiderbiggen.tazza.domain.usecases.GrinderStart
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.grind_decrease
import com.spiderbiggen.tazza.presentation.resources.grind_increase
import com.spiderbiggen.tazza.presentation.resources.grind_range
import com.spiderbiggen.tazza.presentation.resources.label_coarse
import com.spiderbiggen.tazza.presentation.resources.label_dose
import com.spiderbiggen.tazza.presentation.resources.label_fine
import com.spiderbiggen.tazza.presentation.resources.label_grind
import com.spiderbiggen.tazza.presentation.resources.label_grinder
import com.spiderbiggen.tazza.presentation.resources.label_notes
import com.spiderbiggen.tazza.presentation.resources.label_ratio
import com.spiderbiggen.tazza.presentation.resources.label_score
import com.spiderbiggen.tazza.presentation.resources.label_taste
import com.spiderbiggen.tazza.presentation.resources.label_taste_tags
import com.spiderbiggen.tazza.presentation.resources.label_time
import com.spiderbiggen.tazza.presentation.resources.label_yield
import com.spiderbiggen.tazza.presentation.resources.no_grinder
import com.spiderbiggen.tazza.presentation.resources.score_description
import com.spiderbiggen.tazza.presentation.resources.taste_tags_hint
import com.spiderbiggen.tazza.presentation.resources.unit_gram
import com.spiderbiggen.tazza.presentation.resources.unit_second
import org.jetbrains.compose.resources.stringResource

/** What the fields show and how they change it, unless [enabled] is false. */
internal class FormEditor(
    val form: LogBrewForm,
    val enabled: Boolean,
    val onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit,
)

/** The choice of grinder and its grind setting. */
@Composable
internal fun GrinderFields(
    start: EspressoStart,
    editor: FormEditor,
) {
    val chosen = editor.form.grinder(start)
    if (start.grinders.isEmpty()) {
        Text(stringResource(Res.string.no_grinder), color = MaterialTheme.colorScheme.error)
        return
    }
    Labelled(stringResource(Res.string.label_grinder)) {
        if (start.grinders.size == 1 && chosen != null) {
            Text(chosen.name)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
                start.grinders.forEach { grinder ->
                    TazzaFilterChip(
                        selected = grinder.id == chosen?.id,
                        onClick = { editor.onEdit { it.withGrinder(grinder, it.grinder(start)) } },
                        label = grinder.name,
                        enabled = editor.enabled,
                    )
                }
            }
        }
    }
    if (chosen != null) GrindFields(chosen, editor)
}

@Composable
private fun GrindFields(
    grinder: GrinderStart,
    editor: FormEditor,
) {
    val fine = grinder.fine
    Dial(
        label =
            stringResource(if (fine == null) Res.string.label_grind else Res.string.label_coarse),
        value = editor.form.main,
        range = grinder.main,
        enabled = editor.enabled,
        onChange = { value -> editor.onEdit { it.copy(main = value) } },
    )
    if (fine != null) {
        Dial(
            label = stringResource(Res.string.label_fine),
            value = editor.form.fine,
            range = fine,
            enabled = editor.enabled,
            onChange = { value -> editor.onEdit { it.copy(fine = value) } },
        )
    }
}

/** One grinder dial: a value to type or step through, inside [range]. */
@Composable
private fun Dial(
    label: String,
    value: String,
    range: DialRange,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    val number = parseNumber(value)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    Res.string.grind_range,
                    formatNumber(range.min),
                    formatNumber(range.max),
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TazzaStepper(
            value = value,
            onValueChange = onChange,
            onDecrease = { number?.let { onChange(formatNumber(it.stepDown(range))) } },
            onIncrease = { number?.let { onChange(formatNumber(it.stepUp(range))) } },
            valueDescription = label,
            decreaseDescription = stringResource(Res.string.grind_decrease, label.lowercase()),
            increaseDescription = stringResource(Res.string.grind_increase, label.lowercase()),
            canDecrease = number != null && number > range.min,
            canIncrease = number != null && number < range.max,
            isError = value.isNotBlank() && parseSetting(value, range) == null,
            enabled = enabled,
        )
    }
}

/** Dose, yield and time, with the ratio once it is known. */
@Composable
internal fun AmountFields(editor: FormEditor) {
    val gram = stringResource(Res.string.unit_gram)
    Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md)) {
        AmountField(
            editor.form.dose,
            stringResource(Res.string.label_dose),
            gram,
            editor.enabled,
            Modifier.weight(1f),
        ) { value ->
            editor.onEdit { it.copy(dose = value) }
        }
        AmountField(
            editor.form.yield,
            stringResource(Res.string.label_yield),
            gram,
            editor.enabled,
            Modifier.weight(1f),
        ) { value ->
            editor.onEdit { it.copy(yield = value) }
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AmountField(
            editor.form.time,
            stringResource(Res.string.label_time),
            stringResource(Res.string.unit_second),
            editor.enabled,
            Modifier.weight(1f),
        ) { value ->
            editor.onEdit { it.copy(time = value) }
        }
        val dose = parseAmount(editor.form.dose)
        val yield = parseAmount(editor.form.yield)
        Column(Modifier.weight(1f)) {
            if (dose != null && yield != null) {
                StatValue(formatRatio(dose, yield), stringResource(Res.string.label_ratio))
            }
        }
    }
}

@Composable
private fun AmountField(
    value: String,
    label: String,
    unit: String,
    enabled: Boolean,
    modifier: Modifier,
    onChange: (String) -> Unit,
) {
    TazzaTextField(
        value = value,
        onValueChange = onChange,
        label = label,
        modifier = modifier,
        suffix = unit,
        isError = !isOptionalAmount(value),
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

/** How the brew tasted, all optional. */
@Composable
internal fun ResultFields(editor: FormEditor) {
    // Tapping the chosen rating or score again takes it back, since both are optional.
    Labelled(stringResource(Res.string.label_taste)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            BrewRating.entries.forEach { rating ->
                TazzaFilterChip(
                    selected = editor.form.rating == rating,
                    onClick = {
                        editor.onEdit {
                            it.copy(rating = rating.takeIf { _ -> it.rating != rating })
                        }
                    },
                    label = rating.label(),
                    enabled = editor.enabled,
                )
            }
        }
    }
    Labelled(stringResource(Res.string.label_score)) {
        RatingStarsInput(
            rating = editor.form.score,
            onRate = { score ->
                editor.onEdit { it.copy(score = score.takeIf { _ -> it.score != score }) }
            },
            starDescription = { stringResource(Res.string.score_description, it) },
            enabled = editor.enabled,
        )
    }
    TazzaTextField(
        value = editor.form.tasteTags,
        onValueChange = { value -> editor.onEdit { it.copy(tasteTags = value) } },
        label = stringResource(Res.string.label_taste_tags),
        enabled = editor.enabled,
        placeholder = stringResource(Res.string.taste_tags_hint),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )
    TazzaTextField(
        value = editor.form.notes,
        onValueChange = { value -> editor.onEdit { it.copy(notes = value) } },
        label = stringResource(Res.string.label_notes),
        enabled = editor.enabled,
        singleLine = false,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

@Composable
private fun Labelled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

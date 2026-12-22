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

/** The choice of grinder and its grind setting. */
@Composable
internal fun GrinderFields(
    start: EspressoStart,
    form: LogBrewForm,
    onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit,
) {
    val chosen = form.grinder(start)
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
                        onClick = { onEdit { it.withGrinder(grinder, it.grinder(start)) } },
                        label = grinder.name,
                    )
                }
            }
        }
    }
    if (chosen != null) GrindFields(chosen, form, onEdit)
}

@Composable
private fun GrindFields(
    grinder: GrinderStart,
    form: LogBrewForm,
    onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit,
) {
    val fine = grinder.fine
    Dial(
        label =
            stringResource(if (fine == null) Res.string.label_grind else Res.string.label_coarse),
        value = form.main,
        range = grinder.main,
        onChange = { value -> onEdit { it.copy(main = value) } },
    )
    if (fine != null) {
        Dial(
            label = stringResource(Res.string.label_fine),
            value = form.fine,
            range = fine,
            onChange = { value -> onEdit { it.copy(fine = value) } },
        )
    }
}

/** One grinder dial: a value to type or step through, inside [range]. */
@Composable
private fun Dial(label: String, value: String, range: DialRange, onChange: (String) -> Unit) {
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
        )
    }
}

/** Dose, yield and time, with the ratio once it is known. */
@Composable
internal fun AmountFields(form: LogBrewForm, onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit) {
    val gram = stringResource(Res.string.unit_gram)
    Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md)) {
        AmountField(form.dose, stringResource(Res.string.label_dose), gram, Modifier.weight(1f)) {
            value ->
            onEdit { it.copy(dose = value) }
        }
        AmountField(
            form.yield,
            stringResource(Res.string.label_yield),
            gram,
            Modifier.weight(1f),
        ) { value ->
            onEdit { it.copy(yield = value) }
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AmountField(
            form.time,
            stringResource(Res.string.label_time),
            stringResource(Res.string.unit_second),
            Modifier.weight(1f),
        ) { value ->
            onEdit { it.copy(time = value) }
        }
        val dose = parseAmount(form.dose)
        val yield = parseAmount(form.yield)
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
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

/** How the brew tasted, all optional. */
@Composable
internal fun ResultFields(form: LogBrewForm, onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit) {
    // Tapping the chosen rating or score again takes it back, since both are optional.
    Labelled(stringResource(Res.string.label_taste)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            BrewRating.entries.forEach { rating ->
                TazzaFilterChip(
                    selected = form.rating == rating,
                    onClick = {
                        onEdit { it.copy(rating = rating.takeIf { _ -> it.rating != rating }) }
                    },
                    label = rating.label(),
                )
            }
        }
    }
    Labelled(stringResource(Res.string.label_score)) {
        RatingStarsInput(
            rating = form.score,
            onRate = { score ->
                onEdit { it.copy(score = score.takeIf { _ -> it.score != score }) }
            },
            starDescription = { stringResource(Res.string.score_description, it) },
        )
    }
    TazzaTextField(
        value = form.tasteTags,
        onValueChange = { value -> onEdit { it.copy(tasteTags = value) } },
        label = stringResource(Res.string.label_taste_tags),
        placeholder = stringResource(Res.string.taste_tags_hint),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )
    TazzaTextField(
        value = form.notes,
        onValueChange = { value -> onEdit { it.copy(notes = value) } },
        label = stringResource(Res.string.label_notes),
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

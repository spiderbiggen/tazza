package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.NudgeCard
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseAmount
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_roasted
import com.spiderbiggen.tazza.presentation.resources.bag_size
import com.spiderbiggen.tazza.presentation.resources.cancel
import com.spiderbiggen.tazza.presentation.resources.date_pick
import com.spiderbiggen.tazza.presentation.resources.date_three_days
import com.spiderbiggen.tazza.presentation.resources.date_today
import com.spiderbiggen.tazza.presentation.resources.date_week
import com.spiderbiggen.tazza.presentation.resources.date_yesterday
import com.spiderbiggen.tazza.presentation.resources.label_bag_size
import com.spiderbiggen.tazza.presentation.resources.label_roast_date
import com.spiderbiggen.tazza.presentation.resources.ok
import com.spiderbiggen.tazza.presentation.resources.roast_past_peak
import com.spiderbiggen.tazza.presentation.resources.roast_peak
import com.spiderbiggen.tazza.presentation.resources.roast_resting
import com.spiderbiggen.tazza.presentation.resources.size_other
import com.spiderbiggen.tazza.presentation.resources.unit_gram
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

private const val MILLIS_PER_DAY = 86_400_000L

/** The roast dates offered without a calendar, as days before today. */
private val COMMON_ROAST_DATES =
    mapOf(
        0 to Res.string.date_today,
        1 to Res.string.date_yesterday,
        3 to Res.string.date_three_days,
        7 to Res.string.date_week,
    )

/** The roast date: a common one, one from a calendar, or none by tapping the chosen one again. */
@Composable
internal fun RoastDateField(
    form: BagForm,
    today: LocalDate,
    enabled: Boolean,
    onEdit: ((BagForm) -> BagForm) -> Unit,
) {
    var showsCalendar by rememberSaveable { mutableStateOf(false) }
    val common = COMMON_ROAST_DATES.mapKeys { (days, _) -> today.minus(days, DateTimeUnit.DAY) }
    Labelled(stringResource(Res.string.label_roast_date)) {
        ChipRow {
            common.forEach { (date, label) ->
                val isChosen = form.roastedOn == date
                TazzaFilterChip(
                    selected = isChosen,
                    onClick = { onEdit { it.copy(roastedOn = date.takeUnless { isChosen }) } },
                    label = stringResource(label),
                    enabled = enabled,
                )
            }
            TazzaFilterChip(
                selected = form.roastedOn != null && form.roastedOn !in common,
                onClick = { showsCalendar = true },
                label = stringResource(Res.string.date_pick),
                enabled = enabled,
            )
        }
        form.roastedOn?.let { RoastDateCard(it, today) }
    }
    if (showsCalendar) {
        PastDateDialog(
            initial = form.roastedOn,
            last = today,
            onPick = { date -> onEdit { it.copy(roastedOn = date) } },
            onDismiss = { showsCalendar = false },
        )
    }
}

/** Says what the date [roastedOn] means for the coffee. */
@Composable
private fun RoastDateCard(roastedOn: LocalDate, today: LocalDate) {
    val peak = RestStatus.PEAK_DAYS
    val first = roastedOn.plus(peak.first, DateTimeUnit.DAY).toDateText()
    val last = roastedOn.plus(peak.last, DateTimeUnit.DAY).toDateText()
    NudgeCard {
        Column {
            Text(
                stringResource(Res.string.bag_roasted, roastedOn.toDateText()),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                when (RestStatus.of(roastedOn, today)) {
                    is RestStatus.Resting -> stringResource(Res.string.roast_resting, first)
                    RestStatus.Peak -> stringResource(Res.string.roast_peak, last)
                    RestStatus.PastPeak -> stringResource(Res.string.roast_past_peak)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** A calendar with the days up to and including [last]. It works with midnight in UTC. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastDateDialog(
    initial: LocalDate?,
    last: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initial?.let { it.toEpochDays() * MILLIS_PER_DAY },
            initialDisplayedMonthMillis = (initial ?: last).toEpochDays() * MILLIS_PER_DAY,
            yearRange = minOf(last.year - 2, initial?.year ?: last.year)..last.year,
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) =
                        utcTimeMillis / MILLIS_PER_DAY <= last.toEpochDays()

                    override fun isSelectableYear(year: Int) = year <= last.year
                },
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onPick(LocalDate.fromEpochDays(it / MILLIS_PER_DAY))
                    }
                    onDismiss()
                },
                enabled = state.selectedDateMillis != null,
            ) {
                Text(stringResource(Res.string.ok))
            }
        },
        dismissButton = {
            TextButton(onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    ) {
        DatePicker(state)
    }
}

/** The size: a common one, a typed one, or none by tapping the chosen one again. */
@Composable
internal fun SizeField(
    form: BagForm,
    otherSize: TextFieldState,
    enabled: Boolean,
    onEdit: ((BagForm) -> BagForm) -> Unit,
) {
    Labelled(stringResource(Res.string.label_bag_size)) {
        ChipRow {
            BAG_SIZES.forEach { size ->
                val isChosen = form.size == size
                TazzaFilterChip(
                    selected = isChosen,
                    onClick = {
                        onEdit {
                            it.copy(size = size.takeUnless { isChosen }, isOtherSize = false)
                        }
                    },
                    label = stringResource(Res.string.bag_size, formatNumber(size)),
                    enabled = enabled,
                )
            }
            TazzaFilterChip(
                selected = form.isOtherSize,
                onClick = { onEdit { it.copy(size = null, isOtherSize = !it.isOtherSize) } },
                label = stringResource(Res.string.size_other),
                enabled = enabled,
            )
        }
    }
    if (form.isOtherSize) {
        TazzaTextField(
            state = otherSize,
            label = stringResource(Res.string.label_bag_size),
            suffix = stringResource(Res.string.unit_gram),
            isError = otherSize.text.isNotBlank() && parseAmount(form.otherSize) == null,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

@Composable
internal fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) { content() }
}

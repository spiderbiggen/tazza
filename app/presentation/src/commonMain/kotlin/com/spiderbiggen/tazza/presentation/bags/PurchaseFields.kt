package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.components.ChipRow
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_bought
import com.spiderbiggen.tazza.presentation.resources.bag_bought_today
import com.spiderbiggen.tazza.presentation.resources.bag_opened
import com.spiderbiggen.tazza.presentation.resources.bag_opened_today
import com.spiderbiggen.tazza.presentation.resources.date_pick_opened
import com.spiderbiggen.tazza.presentation.resources.date_pick_purchase
import com.spiderbiggen.tazza.presentation.resources.label_bag_details
import com.spiderbiggen.tazza.presentation.resources.label_notes
import com.spiderbiggen.tazza.presentation.resources.label_price
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** When the bag was bought and opened, its price and notes. All can be left out. */
@Composable
internal fun PurchaseFields(
    state: BagFormUiState.Content,
    texts: BagFormTexts,
    onEdit: ((BagForm) -> BagForm) -> Unit,
) {
    val form = state.form
    Labelled(stringResource(Res.string.label_bag_details)) {
        DateField(
            date = form.purchasedOn,
            today = state.today,
            labels = purchaseLabels,
            enabled = state.canEdit,
            onChange = { date -> onEdit { it.copy(purchasedOn = date) } },
        )
        DateField(
            date = form.openedOn,
            today = state.today,
            labels = openedLabels,
            enabled = state.canEdit,
            last = state.stored?.finishedOn ?: state.today,
            onChange = { date -> onEdit { it.copy(openedOn = date) } },
        )
    }
    TazzaTextField(
        state = texts.price,
        label = stringResource(Res.string.label_price),
        isError = form.isPriceWrong,
        enabled = state.canEdit,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    TazzaTextField(
        state = texts.notes,
        label = stringResource(Res.string.label_notes),
        singleLine = false,
        enabled = state.canEdit,
    )
}

/** What the chips of a date say: for today, for another [chosen] date, and to [pick] one. */
private class DateLabels(
    val today: StringResource,
    val chosen: StringResource,
    val pick: StringResource,
)

private val purchaseLabels =
    DateLabels(Res.string.bag_bought_today, Res.string.bag_bought, Res.string.date_pick_purchase)
private val openedLabels =
    DateLabels(Res.string.bag_opened_today, Res.string.bag_opened, Res.string.date_pick_opened)

/** A date up to [last]: today, one from a calendar, or none by tapping the chosen one. */
@Composable
private fun DateField(
    date: LocalDate?,
    today: LocalDate,
    labels: DateLabels,
    enabled: Boolean,
    last: LocalDate = today,
    onChange: (LocalDate?) -> Unit,
) {
    var showsCalendar by rememberSaveable { mutableStateOf(false) }
    ChipRow {
        if (date != null || today <= last) {
            TazzaFilterChip(
                selected = date != null,
                onClick = { onChange(if (date == null) today else null) },
                label =
                    if (date == null || date == today) stringResource(labels.today)
                    else stringResource(labels.chosen, date.toDateText()),
                enabled = enabled,
            )
        }
        TazzaFilterChip(
            selected = false,
            onClick = { showsCalendar = true },
            label = stringResource(labels.pick),
            enabled = enabled,
        )
    }
    if (showsCalendar) {
        PastDateDialog(date, last, onChange) { showsCalendar = false }
    }
}

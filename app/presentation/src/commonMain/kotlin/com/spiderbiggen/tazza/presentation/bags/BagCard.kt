package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.usecases.BagDetail
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_bought
import com.spiderbiggen.tazza.presentation.resources.bag_edit
import com.spiderbiggen.tazza.presentation.resources.bag_finish
import com.spiderbiggen.tazza.presentation.resources.bag_finished
import com.spiderbiggen.tazza.presentation.resources.bag_grams_left_of
import com.spiderbiggen.tazza.presentation.resources.bag_opened
import com.spiderbiggen.tazza.presentation.resources.bag_price
import com.spiderbiggen.tazza.presentation.resources.bag_reopen
import com.spiderbiggen.tazza.presentation.resources.bag_this
import com.spiderbiggen.tazza.presentation.resources.brews_left
import com.spiderbiggen.tazza.presentation.resources.day_count
import com.spiderbiggen.tazza.presentation.resources.delete
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The facts of the bag itself, and what can be done with it. [enabled] is false during a change.
 */
@Composable
internal fun BagCard(
    detail: BagDetail,
    today: LocalDate,
    enabled: Boolean,
    actions: BagDetailActions,
    onAskToDelete: () -> Unit,
) {
    val bag = detail.bag
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        ) {
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(
                    stringResource(Res.string.bag_this),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                val days =
                    bag.roastedOn
                        ?.daysUntil(today)
                        ?.takeIf { it >= 0 && !bag.isFinished }
                        ?.let { pluralStringResource(Res.plurals.day_count, it, it) }
                Muted(listOfNotNull(bag.roastText(), days).joinToString(" \u00B7 "))
            }
            bag.finishedOn?.let { Muted(stringResource(Res.string.bag_finished, it.toDateText())) }
            PurchaseFacts(bag)
            GramsLeft(detail)
            FlowRow {
                TextButton({ actions.onEdit(bag) }, enabled = enabled) {
                    Text(stringResource(Res.string.bag_edit))
                }
                TextButton(actions.onToggleFinished, enabled = enabled) {
                    Text(
                        stringResource(
                            if (bag.isFinished) Res.string.bag_reopen else Res.string.bag_finish
                        )
                    )
                }
                TextButton(onAskToDelete, enabled = enabled) {
                    Text(
                        stringResource(Res.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** When the [bag] was bought and opened, its price and notes, as far as they are known. */
@Composable
private fun PurchaseFacts(bag: Bag) {
    val facts =
        listOfNotNull(
            bag.purchasedOn?.let { stringResource(Res.string.bag_bought, it.toDateText()) },
            bag.priceCents?.let { stringResource(Res.string.bag_price, formatPrice(it)) },
            bag.openedOn?.let { stringResource(Res.string.bag_opened, it.toDateText()) },
        )
    if (facts.isNotEmpty()) Muted(facts.joinToString(" \u00B7 "))
    bag.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
}

/** What is left of the bag, unless its weight is not known. */
@Composable
private fun GramsLeft(detail: BagDetail) {
    val weight = detail.bag.weightG ?: return
    val left = detail.gramsLeft ?: return
    LinearProgressIndicator(
        progress = { (left / weight).toFloat() },
        // The text below it says the same.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Muted(
            stringResource(Res.string.bag_grams_left_of, formatNumber(left), formatNumber(weight))
        )
        if (!detail.bag.isFinished) {
            detail.brewsLeft?.let {
                Muted(pluralStringResource(Res.plurals.brews_left, it, it))
            }
        }
    }
}

package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.design.components.PillTone
import com.spiderbiggen.tazza.design.components.StatusPill
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_no_roast_date
import com.spiderbiggen.tazza.presentation.resources.bag_past_peak
import com.spiderbiggen.tazza.presentation.resources.bag_peak
import com.spiderbiggen.tazza.presentation.resources.bag_resting
import com.spiderbiggen.tazza.presentation.resources.bag_roasted
import com.spiderbiggen.tazza.presentation.resources.bag_size
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** When the bag was roasted, for example "Roasted 12 Dec 2026". */
@Composable
internal fun Bag.roastText(): String =
    roastedOn?.let { stringResource(Res.string.bag_roasted, it.toDateText()) }
        ?: stringResource(Res.string.bag_no_roast_date)

/** What tells the bag from others of the bean, for example "Roasted 12 Dec 2026 · 250 g". */
@Composable
internal fun Bag.label(): String =
    listOfNotNull(
            roastText(),
            weightG?.let { stringResource(Res.string.bag_size, formatNumber(it)) },
        )
        .joinToString(" \u00B7 ")

/** The rest status on [today] of a coffee that was [roastedOn] a day. */
@Composable
internal fun RestStatusPill(roastedOn: LocalDate, today: LocalDate) {
    when (val status = RestStatus.of(roastedOn, today)) {
        is RestStatus.Resting ->
            StatusPill(stringResource(Res.string.bag_resting, status.daysLeft), PillTone.Rest)
        RestStatus.Peak -> StatusPill(stringResource(Res.string.bag_peak), PillTone.Ok)
        RestStatus.PastPeak -> StatusPill(stringResource(Res.string.bag_past_peak), PillTone.Warn)
    }
}

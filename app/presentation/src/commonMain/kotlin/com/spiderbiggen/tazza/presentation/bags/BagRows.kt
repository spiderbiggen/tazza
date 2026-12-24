package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RatingStars
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.domain.usecases.BagOverview
import com.spiderbiggen.tazza.domain.usecases.FinishedBean
import com.spiderbiggen.tazza.presentation.beans.originText
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowDivider
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.navigation.BagDetailKey
import com.spiderbiggen.tazza.presentation.navigation.markShown
import com.spiderbiggen.tazza.presentation.photos.BeanPicture
import com.spiderbiggen.tazza.presentation.preview.sampleBags
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_buy_again
import com.spiderbiggen.tazza.presentation.resources.bag_count
import com.spiderbiggen.tazza.presentation.resources.bag_finished
import com.spiderbiggen.tazza.presentation.resources.bag_grams_left
import com.spiderbiggen.tazza.presentation.resources.bags_finished_empty
import com.spiderbiggen.tazza.presentation.resources.bags_search
import com.spiderbiggen.tazza.presentation.resources.bags_search_empty
import com.spiderbiggen.tazza.presentation.resources.brew_count
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The open [bags] with the status they have [today]. */
@Composable
internal fun OpenBags(bags: List<BagOverview>, today: LocalDate, onClick: (BagId) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(bags, key = { _, item -> item.bag.id.value }) { index, item ->
            if (index > 0) RowDivider()
            OpenBagRow(item, today) { onClick(item.bag.id) }
        }
    }
}

@Composable
private fun OpenBagRow(item: BagOverview, today: LocalDate, onClick: () -> Unit) {
    val bean = item.bean.bean
    Row(
        Modifier.fillMaxWidth()
            .markShown(BagDetailKey(item.bag.id.value))
            .clickable(onClick = onClick)
            .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
    ) {
        BeanPicture(bean)
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
            RowTitle(bean.name)
            bean.originText()?.let { Muted(it) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                BeanRoast(bean)
                item.gramsLeft?.let {
                    Muted(stringResource(Res.string.bag_grams_left, formatNumber(it)))
                }
                item.bag.roastedOn?.let { RestStatusPill(RestStatus.of(it, today)) }
            }
        }
    }
}

/** The finished bags per bean, with a search by the name of the bean or roaster. */
@Composable
internal fun FinishedBags(beans: List<FinishedBean>, actions: BagListActions) {
    if (beans.isEmpty()) {
        MessageState(stringResource(Res.string.bags_finished_empty))
        return
    }
    val search = rememberTextFieldState()
    val found = beans.filter { it.matches(search.text.trim()) }
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "search") {
            TazzaTextField(
                search,
                stringResource(Res.string.bags_search),
                Modifier.fillMaxWidth().padding(TazzaTheme.spacing.lg),
            )
        }
        if (found.isEmpty()) {
            item(key = "none") {
                Muted(
                    stringResource(Res.string.bags_search_empty),
                    Modifier.padding(horizontal = TazzaTheme.spacing.lg),
                )
            }
        }
        items(found, key = { it.bean.bean.id.value }) { FinishedBeanRow(it, actions) }
    }
}

private fun FinishedBean.matches(search: CharSequence): Boolean =
    bean.bean.name.contains(search, ignoreCase = true) ||
        bean.roasterName?.contains(search, ignoreCase = true) == true

@Composable
private fun FinishedBeanRow(item: FinishedBean, actions: BagListActions) {
    val bean = item.bean.bean
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val toggle = { isExpanded = !isExpanded }
    Column {
        Row(
            Modifier.fillMaxWidth()
                .clickable(onClick = toggle)
                .semantics {
                    if (isExpanded) collapse { toggle().let { true } }
                    else expand { toggle().let { true } }
                }
                .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        ) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
            ) {
                RowTitle(bean.name)
                Muted(
                    listOfNotNull(
                            item.bean.roasterName,
                            pluralStringResource(
                                Res.plurals.bag_count,
                                item.bags.size,
                                item.bags.size,
                            ),
                            brewCount(item.brewCount),
                        )
                        .joinToString(" \u00B7 ")
                )
                BeanRoast(bean)
            }
            Column(horizontalAlignment = Alignment.End) {
                item.averageScore?.let { RatingStars(it) }
                Muted(if (isExpanded) "\u25BE" else "\u25B8")
            }
        }
        if (isExpanded) ExpandedBags(item, actions)
    }
}

@Composable
private fun ExpandedBags(item: FinishedBean, actions: BagListActions) {
    TazzaCard(
        Modifier.fillMaxWidth()
            .padding(horizontal = TazzaTheme.spacing.lg)
            .padding(bottom = TazzaTheme.spacing.sm)
    ) {
        Column {
            item.bags.forEach { FinishedBagRow(it) { actions.onBagClick(it.bag.id) } }
            FilledTonalButton(
                { actions.onBuyAgain(item.bean.bean.id) },
                Modifier.padding(TazzaTheme.spacing.md),
            ) {
                Text(stringResource(Res.string.bag_buy_again))
            }
        }
    }
}

@Composable
private fun FinishedBagRow(item: BagOverview, onClick: () -> Unit) {
    val finished =
        item.bag.finishedOn?.let { stringResource(Res.string.bag_finished, it.toDateText()) }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(TazzaTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.bag.roastText(), style = MaterialTheme.typography.bodyMedium)
            Muted(listOfNotNull(finished, brewCount(item.brewCount)).joinToString(" \u00B7 "))
        }
        item.averageScore?.let { RatingStars(it) }
    }
}

@Composable
private fun brewCount(count: Int): String =
    pluralStringResource(Res.plurals.brew_count, count, count)

@PreviewLightDark
@Composable
private fun FinishedBagsPreview() {
    TazzaTheme { FinishedBags(sampleBags.finished, BagListActions()) }
}

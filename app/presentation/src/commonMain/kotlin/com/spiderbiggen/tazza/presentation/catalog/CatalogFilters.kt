package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brewers_title
import com.spiderbiggen.tazza.presentation.resources.catalog_all
import com.spiderbiggen.tazza.presentation.resources.catalog_beans
import com.spiderbiggen.tazza.presentation.resources.catalog_clear
import com.spiderbiggen.tazza.presentation.resources.catalog_filter_value
import com.spiderbiggen.tazza.presentation.resources.catalog_filter_values
import com.spiderbiggen.tazza.presentation.resources.catalog_in_my_bags
import com.spiderbiggen.tazza.presentation.resources.catalog_roasters
import com.spiderbiggen.tazza.presentation.resources.filter_flavour
import com.spiderbiggen.tazza.presentation.resources.filter_origin
import com.spiderbiggen.tazza.presentation.resources.filter_process
import com.spiderbiggen.tazza.presentation.resources.filter_roast
import com.spiderbiggen.tazza.presentation.resources.grinders_title
import com.spiderbiggen.tazza.presentation.resources.origin_blend
import com.spiderbiggen.tazza.presentation.resources.roast_dark
import com.spiderbiggen.tazza.presentation.resources.roast_light
import com.spiderbiggen.tazza.presentation.resources.roast_medium
import org.jetbrains.compose.resources.stringResource

/** Changes the selection. */
internal typealias OnSelect = ((CatalogSelection) -> CatalogSelection) -> Unit

/** A filter of beans that has a sheet with its values. */
internal enum class BeanFilterKind {
    Roast,
    Origin,
    Process,
    Flavour,
}

/** What to show of the catalog. */
@Composable
internal fun CatalogTypes(selected: CatalogType, onSelect: OnSelect) {
    val focus = LocalFocusManager.current
    ChipRow {
        CatalogType.entries.forEach { type ->
            TazzaFilterChip(
                selected = type == selected,
                onClick = {
                    focus.clearFocus()
                    onSelect { it.copy(type = type) }
                },
                label = type.label(),
            )
        }
    }
}

/** The filters for beans, with the sheet of the one that is open. */
@Composable
internal fun BeanFilters(
    content: CatalogContent.Loaded,
    selection: CatalogSelection,
    onSelect: OnSelect,
) {
    val focus = LocalFocusManager.current
    var open by rememberSaveable { mutableStateOf<BeanFilterKind?>(null) }
    ChipRow {
        BeanFilterKind.entries.forEach { kind ->
            val value = kind.valueText(selection, content.options)
            TazzaFilterChip(
                selected = value != null,
                onClick = {
                    // Or the keyboard for the search comes back when the sheet closes.
                    focus.clearFocus()
                    open = kind
                },
                label =
                    if (value == null) kind.label()
                    else stringResource(Res.string.catalog_filter_value, kind.label(), value),
                opensMenu = true,
            )
        }
        if (content.hasBags) {
            TazzaFilterChip(
                selected = selection.isInBags,
                onClick = { onSelect { it.copy(isInBags = !it.isInBags) } },
                label = stringResource(Res.string.catalog_in_my_bags),
            )
        }
        if (selection.hasBeanFilter) {
            TextButton({ onSelect { it.withoutBeanFilters() } }) {
                Text(stringResource(Res.string.catalog_clear))
            }
        }
    }
    open?.let { BeanFilterSheet(it, content, selection, onSelect, onDismiss = { open = null }) }
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState())
            .padding(horizontal = TazzaTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The value of the filter, or null when it is not set. */
@Composable
private fun BeanFilterKind.valueText(
    selection: CatalogSelection,
    options: BeanFilterOptions,
): String? =
    when (this) {
        BeanFilterKind.Roast -> selection.roast?.label()
        BeanFilterKind.Origin -> selection.origin?.label()
        BeanFilterKind.Process -> selection.process
        BeanFilterKind.Flavour -> {
            val names = options.flavorTags.filter { it.id.value in selection.flavorTags }
            val first = names.firstOrNull()?.name
            if (first == null || names.size == 1) first
            else stringResource(Res.string.catalog_filter_values, first, names.size - 1)
        }
    }

@Composable
internal fun CatalogType.label(): String =
    stringResource(
        when (this) {
            CatalogType.All -> Res.string.catalog_all
            CatalogType.Beans -> Res.string.catalog_beans
            CatalogType.Roasters -> Res.string.catalog_roasters
            CatalogType.Grinders -> Res.string.grinders_title
            CatalogType.Brewers -> Res.string.brewers_title
        }
    )

@Composable
internal fun BeanFilterKind.label(): String =
    stringResource(
        when (this) {
            BeanFilterKind.Roast -> Res.string.filter_roast
            BeanFilterKind.Origin -> Res.string.filter_origin
            BeanFilterKind.Process -> Res.string.filter_process
            BeanFilterKind.Flavour -> Res.string.filter_flavour
        }
    )

@Composable
internal fun RoastGroup.label(): String =
    stringResource(
        when (this) {
            RoastGroup.Light -> Res.string.roast_light
            RoastGroup.Medium -> Res.string.roast_medium
            RoastGroup.Dark -> Res.string.roast_dark
        }
    )

@Composable
internal fun BeanOrigin.label(): String = country ?: stringResource(Res.string.origin_blend)

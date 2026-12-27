package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaClearButton
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowDivider
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.gear.facts
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bean_title
import com.spiderbiggen.tazza.presentation.resources.add_brewer_title
import com.spiderbiggen.tazza.presentation.resources.add_grinder_title
import com.spiderbiggen.tazza.presentation.resources.add_roaster_title
import com.spiderbiggen.tazza.presentation.resources.add_to_catalog
import com.spiderbiggen.tazza.presentation.resources.beans_empty
import com.spiderbiggen.tazza.presentation.resources.catalog_incomplete
import com.spiderbiggen.tazza.presentation.resources.catalog_no_filter_match
import com.spiderbiggen.tazza.presentation.resources.catalog_no_match
import com.spiderbiggen.tazza.presentation.resources.catalog_nothing
import com.spiderbiggen.tazza.presentation.resources.catalog_search
import com.spiderbiggen.tazza.presentation.resources.catalog_search_clear
import com.spiderbiggen.tazza.presentation.resources.retry
import com.spiderbiggen.tazza.presentation.scan.ScanButton
import org.jetbrains.compose.resources.stringResource

/** The least width of a row. With room for more they are next to each other. */
private val COLUMN_WIDTH = 360.dp

/** The search, the filters and what they leave of the catalog. */
@Composable
internal fun CatalogList(
    content: CatalogContent.Loaded,
    selection: CatalogSelection,
    search: TextFieldState,
    actions: CatalogActions,
    modifier: Modifier = Modifier,
) {
    val side = Modifier.padding(horizontal = TazzaTheme.spacing.lg)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = (maxWidth / COLUMN_WIDTH).toInt().coerceAtLeast(1)
        LazyColumn(Modifier.fillMaxSize()) {
            // They scroll along, so large text or a keyboard leaves room for the rows.
            item(key = "search") {
                CatalogSearch(
                    search,
                    stringResource(Res.string.catalog_search),
                    actions.onScanned,
                    side.fillMaxWidth(),
                )
            }
            item(key = "types") { CatalogTypes(selection.type, actions.onSelect) }
            if (selection.type == CatalogType.Beans) {
                item(key = "filters") { BeanFilters(content, selection, actions.onSelect) }
            }
            if (content.isIncomplete) item(key = "incomplete") { Incomplete(actions.onRetry) }
            if (content.matches.isEmpty) {
                item(key = "nothing") {
                    NothingFound(selection, content.hasBeanFilter, actions.onAdd)
                }
            }
            sections(content, selection.type == CatalogType.All, columns, actions)
        }
    }
}

private fun LazyListScope.sections(
    content: CatalogContent.Loaded,
    hasHeadings: Boolean,
    columns: Int,
    actions: CatalogActions,
) {
    val matches = content.matches
    // Opens the form for a row, or null when the user may not change it.
    fun edit(kind: CatalogKind, id: String, creator: UserId?): (() -> Unit)? =
        if (content.user?.mayChange(creator) == true) ({ actions.onEdit(kind, id) }) else null
    section(CatalogType.Beans, matches.beans, hasHeadings, columns, { it.item.bean.id.value }) {
        CatalogBeanRow(it, actions)
    }
    section(CatalogType.Roasters, matches.roasters, hasHeadings, columns, { it.id.value }) { roaster
        ->
        CatalogRoasterRow(
            roaster,
            onClick = { actions.onSelect { CatalogSelection(roaster.name, CatalogType.Beans) } },
            onEdit = edit(CatalogKind.Roaster, roaster.id.value, roaster.createdBy),
        )
    }
    section(CatalogType.Grinders, matches.grinders, hasHeadings, columns, { it.id.value }) { model
        ->
        val id = model.id.value
        CatalogGearRow(
            model.fullName,
            model.facts(),
            onAdd = actions.onAddGear?.let { onAdd -> { onAdd(GearKind.Grinder, id) } },
            onEdit = edit(CatalogKind.Grinder, id, model.createdBy),
        )
    }
    section(CatalogType.Brewers, matches.brewers, hasHeadings, columns, { it.id.value }) { model ->
        val id = model.id.value
        CatalogGearRow(
            model.fullName,
            model.facts(),
            onAdd = actions.onAddGear?.let { onAdd -> { onAdd(GearKind.Brewer, id) } },
            onEdit = edit(CatalogKind.Brewer, id, model.createdBy),
        )
    }
}

private fun <T> LazyListScope.section(
    type: CatalogType,
    rows: List<T>,
    hasHeading: Boolean,
    columns: Int,
    id: (T) -> String,
    row: @Composable (T) -> Unit,
) {
    if (hasHeading && rows.isNotEmpty()) {
        item(key = "$type heading") {
            Text(
                type.label(),
                Modifier.padding(horizontal = TazzaTheme.spacing.lg)
                    .padding(top = TazzaTheme.spacing.lg)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
    itemsIndexed(rows.chunked(columns), key = { _, line -> "$type ${id(line.first())}" }) {
        index,
        line ->
        if (index > 0) RowDivider()
        Row {
            line.forEach { Box(Modifier.weight(1f)) { row(it) } }
            // The last ones stay as wide as those above.
            repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** The field to [search] in, or to scan a barcode with. */
@Composable
internal fun CatalogSearch(
    search: TextFieldState,
    label: String,
    onScanned: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaTextField(
        search,
        label,
        modifier,
        trailingIcon = {
            Row {
                if (search.text.isNotEmpty()) ClearSearch(search)
                ScanButton(onScanned)
            }
        },
    )
}

@Composable
private fun ClearSearch(search: TextFieldState) {
    TazzaClearButton(
        { search.clearText() },
        stringResource(Res.string.catalog_search_clear),
    )
}

/** Says that a part of the catalog is missing. */
@Composable
internal fun Incomplete(onRetry: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = TazzaTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Muted(stringResource(Res.string.catalog_incomplete), Modifier.weight(1f))
        TextButton(onRetry) { Text(stringResource(Res.string.retry)) }
    }
}

/** Says what adding something leads to while the catalog shows this type. */
@Composable
internal fun CatalogType.addLabel(): String =
    stringResource(
        when (this) {
            CatalogType.All -> Res.string.add_to_catalog
            CatalogType.Beans -> Res.string.add_bean_title
            CatalogType.Roasters -> Res.string.add_roaster_title
            CatalogType.Grinders -> Res.string.add_grinder_title
            CatalogType.Brewers -> Res.string.add_brewer_title
        }
    )

@Composable
private fun NothingFound(selection: CatalogSelection, hasBeanFilter: Boolean, onAdd: () -> Unit) {
    val query = selection.query.trim()
    Column(
        Modifier.fillMaxWidth().padding(TazzaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Muted(
            when {
                selection.type == CatalogType.Beans && hasBeanFilter ->
                    stringResource(Res.string.catalog_no_filter_match)
                query.isNotEmpty() -> stringResource(Res.string.catalog_no_match, query)
                selection.type == CatalogType.Beans -> stringResource(Res.string.beans_empty)
                else -> stringResource(Res.string.catalog_nothing)
            }
        )
        Button(onAdd) { Text(selection.type.addLabel()) }
    }
}

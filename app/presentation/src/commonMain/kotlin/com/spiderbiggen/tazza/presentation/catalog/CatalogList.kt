package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaClearButton
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowDivider
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.gear.facts
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bean
import com.spiderbiggen.tazza.presentation.resources.beans_empty
import com.spiderbiggen.tazza.presentation.resources.catalog_incomplete
import com.spiderbiggen.tazza.presentation.resources.catalog_no_filter_match
import com.spiderbiggen.tazza.presentation.resources.catalog_no_match
import com.spiderbiggen.tazza.presentation.resources.catalog_nothing
import com.spiderbiggen.tazza.presentation.resources.catalog_search
import com.spiderbiggen.tazza.presentation.resources.catalog_search_clear
import com.spiderbiggen.tazza.presentation.resources.retry
import org.jetbrains.compose.resources.stringResource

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
    LazyColumn(modifier.fillMaxSize()) {
        // They scroll along, so large text or a keyboard leaves room for the rows.
        item(key = "search") {
            TazzaTextField(
                search,
                stringResource(Res.string.catalog_search),
                side.fillMaxWidth(),
                trailingIcon = if (search.text.isEmpty()) null else ({ ClearSearch(search) }),
            )
        }
        item(key = "types") { CatalogTypes(selection.type, actions.onSelect) }
        if (selection.type == CatalogType.Beans) {
            item(key = "filters") { BeanFilters(content, selection, actions.onSelect) }
        }
        if (content.isIncomplete) item(key = "incomplete") { Incomplete(actions.onRetry) }
        if (content.matches.isEmpty) {
            item(key = "nothing") { NothingFound(selection, actions.onAddBean) }
        }
        sections(content.matches, selection.type == CatalogType.All, actions)
    }
}

private fun LazyListScope.sections(
    matches: CatalogMatches,
    hasHeadings: Boolean,
    actions: CatalogActions,
) {
    section(CatalogType.Beans, matches.beans, hasHeadings, { it.item.bean.id.value }) {
        CatalogBeanRow(it, actions)
    }
    section(CatalogType.Roasters, matches.roasters, hasHeadings, { it.id.value }) { roaster ->
        CatalogRoasterRow(roaster) {
            actions.onSelect { CatalogSelection(roaster.name, CatalogType.Beans) }
        }
    }
    section(CatalogType.Grinders, matches.grinders, hasHeadings, { it.id.value }) { model ->
        CatalogGearRow(model.fullName, model.facts()) {
            actions.onAddGear(GearKind.Grinder, model.id.value)
        }
    }
    section(CatalogType.Brewers, matches.brewers, hasHeadings, { it.id.value }) { model ->
        CatalogGearRow(model.fullName, model.facts()) {
            actions.onAddGear(GearKind.Brewer, model.id.value)
        }
    }
}

private fun <T> LazyListScope.section(
    type: CatalogType,
    rows: List<T>,
    hasHeading: Boolean,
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
    itemsIndexed(rows, key = { _, item -> "$type ${id(item)}" }) { index, item ->
        if (index > 0) RowDivider()
        row(item)
    }
}

@Composable
private fun ClearSearch(search: TextFieldState) {
    TazzaClearButton(
        { search.clearText() },
        stringResource(Res.string.catalog_search_clear),
    )
}

@Composable
private fun Incomplete(onRetry: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = TazzaTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Muted(stringResource(Res.string.catalog_incomplete), Modifier.weight(1f))
        TextButton(onRetry) { Text(stringResource(Res.string.retry)) }
    }
}

@Composable
private fun NothingFound(selection: CatalogSelection, onAddBean: () -> Unit) {
    val query = selection.query.trim()
    Column(
        Modifier.fillMaxWidth().padding(TazzaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Muted(
            when {
                selection.type == CatalogType.Beans && selection.hasBeanFilter ->
                    stringResource(Res.string.catalog_no_filter_match)
                query.isNotEmpty() -> stringResource(Res.string.catalog_no_match, query)
                selection.type == CatalogType.Beans -> stringResource(Res.string.beans_empty)
                else -> stringResource(Res.string.catalog_nothing)
            }
        )
        if (selection.type == CatalogType.All || selection.type == CatalogType.Beans) {
            Button(onAddBean) { Text(stringResource(Res.string.add_bean)) }
        }
    }
}

package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.catalog_any
import com.spiderbiggen.tazza.presentation.resources.catalog_any_flavour
import com.spiderbiggen.tazza.presentation.resources.catalog_show_beans
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The values of the filter of this [kind]. Choosing one closes it, unless several can be chosen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BeanFilterSheet(
    kind: BeanFilterKind,
    content: CatalogContent.Loaded,
    selection: CatalogSelection,
    onSelect: OnSelect,
    onDismiss: () -> Unit,
) {
    fun choose(change: (CatalogSelection) -> CatalogSelection) {
        onSelect(change)
        onDismiss()
    }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(true)) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TazzaTheme.spacing.lg)
                .padding(bottom = TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        ) {
            Text(
                kind.label(),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            when (kind) {
                BeanFilterKind.Roast ->
                    OneOf(RoastGroup.entries, selection.roast, { it.label() }) { roast ->
                        choose { it.copy(roast = roast) }
                    }
                BeanFilterKind.Origin ->
                    OneOf(content.options.origins, selection.origin, { it.label() }) { origin ->
                        choose { it.copy(origin = origin) }
                    }
                BeanFilterKind.Process ->
                    OneOf(content.options.processes, selection.process, { it }) { process ->
                        choose { it.copy(process = process) }
                    }
                BeanFilterKind.Flavour -> {
                    Flavours(content.options.flavorTags, selection.flavorTags, onSelect)
                    val count = content.matches.beans.size
                    Button(onDismiss, Modifier.fillMaxWidth()) {
                        Text(pluralStringResource(Res.plurals.catalog_show_beans, count, count))
                    }
                }
            }
        }
    }
}

/** One of the [options], or "Any" for null. */
@Composable
private fun <T : Any> OneOf(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onChoose: (T?) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        TazzaFilterChip(
            selected == null,
            { onChoose(null) },
            stringResource(Res.string.catalog_any),
        )
        options.forEach { TazzaFilterChip(it == selected, { onChoose(it) }, label(it)) }
    }
}

@Composable
private fun Flavours(tags: List<FlavorTag>, selected: Set<String>, onSelect: OnSelect) {
    Muted(stringResource(Res.string.catalog_any_flavour))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        tags.forEach { tag ->
            val id = tag.id.value
            TazzaFilterChip(
                selected = id in selected,
                onClick = {
                    onSelect {
                        val tags = it.flavorTags
                        it.copy(flavorTags = if (id in tags) tags - id else tags + id)
                    }
                },
                label = tag.name,
            )
        }
    }
}

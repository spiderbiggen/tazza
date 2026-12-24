package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_kind_bean
import com.spiderbiggen.tazza.presentation.resources.add_kind_bean_hint
import com.spiderbiggen.tazza.presentation.resources.add_kind_brewer
import com.spiderbiggen.tazza.presentation.resources.add_kind_brewer_hint
import com.spiderbiggen.tazza.presentation.resources.add_kind_grinder
import com.spiderbiggen.tazza.presentation.resources.add_kind_grinder_hint
import com.spiderbiggen.tazza.presentation.resources.add_kind_roaster
import com.spiderbiggen.tazza.presentation.resources.add_kind_roaster_hint
import com.spiderbiggen.tazza.presentation.resources.add_kind_shop
import com.spiderbiggen.tazza.presentation.resources.add_kind_shop_hint
import com.spiderbiggen.tazza.presentation.resources.add_to_catalog
import com.spiderbiggen.tazza.presentation.resources.add_to_catalog_hint
import com.spiderbiggen.tazza.presentation.resources.go_back
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The choice of what to add to the shared catalog. */
@Composable
internal fun AddToCatalogScreen(
    onBack: () -> Unit,
    onAddBean: () -> Unit,
    onAdd: (CatalogKind) -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.add_to_catalog), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(onBack, stringResource(Res.string.go_back)) },
    ) { padding ->
        FormColumn(padding) {
            Muted(stringResource(Res.string.add_to_catalog_hint))
            Choice(Res.string.add_kind_bean, Res.string.add_kind_bean_hint, onAddBean)
            Choice(Res.string.add_kind_roaster, Res.string.add_kind_roaster_hint) {
                onAdd(CatalogKind.Roaster)
            }
            Choice(Res.string.add_kind_grinder, Res.string.add_kind_grinder_hint) {
                onAdd(CatalogKind.Grinder)
            }
            Choice(Res.string.add_kind_brewer, Res.string.add_kind_brewer_hint) {
                onAdd(CatalogKind.Brewer)
            }
            Choice(Res.string.add_kind_shop, Res.string.add_kind_shop_hint, onImport)
        }
    }
}

@Composable
private fun Choice(name: StringResource, hint: StringResource, onClick: () -> Unit) {
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(TazzaTheme.spacing.lg)
        ) {
            RowTitle(stringResource(name))
            Muted(stringResource(hint))
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AddToCatalogPreview() {
    TazzaTheme { AddToCatalogScreen(onBack = {}, onAddBean = {}, onAdd = {}, onImport = {}) }
}

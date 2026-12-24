package com.spiderbiggen.tazza.presentation.imports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.PillTone
import com.spiderbiggen.tazza.design.components.StatusPill
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopProduct
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.bags.BeanRoast
import com.spiderbiggen.tazza.presentation.beans.originText
import com.spiderbiggen.tazza.presentation.catalog.CatalogRow
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.SubmitButton
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleShop
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.import_add
import com.spiderbiggen.tazza.presentation.resources.import_address
import com.spiderbiggen.tazza.presentation.resources.import_all
import com.spiderbiggen.tazza.presentation.resources.import_choose
import com.spiderbiggen.tazza.presentation.resources.import_existing_roaster
import com.spiderbiggen.tazza.presentation.resources.import_hint
import com.spiderbiggen.tazza.presentation.resources.import_in_catalog
import com.spiderbiggen.tazza.presentation.resources.import_incomplete
import com.spiderbiggen.tazza.presentation.resources.import_limit
import com.spiderbiggen.tazza.presentation.resources.import_no_coffee
import com.spiderbiggen.tazza.presentation.resources.import_none
import com.spiderbiggen.tazza.presentation.resources.import_not_added
import com.spiderbiggen.tazza.presentation.resources.import_other_hide
import com.spiderbiggen.tazza.presentation.resources.import_other_show
import com.spiderbiggen.tazza.presentation.resources.import_read
import com.spiderbiggen.tazza.presentation.resources.import_title
import com.spiderbiggen.tazza.presentation.resources.label_roaster
import com.spiderbiggen.tazza.presentation.resources.log_in
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the user can do on the import screen. */
internal class ShopImportActions(
    val onRead: () -> Unit = {},
    val onToggle: (BeanId) -> Unit = {},
    val onToggleAll: () -> Unit = {},
    val onToggleOther: () -> Unit = {},
    val onAdd: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Adding the beans of a shop, connected to its [viewModel]. */
@Composable
internal fun ShopImportScreen(
    viewModel: ShopImportViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) { if (state.isDone) onDone() }
    ShopImportScreen(
        state = state,
        address = viewModel.address,
        roasterName = viewModel.roasterName,
        actions =
            ShopImportActions(
                onRead = viewModel::read,
                onToggle = viewModel::toggle,
                onToggleAll = viewModel::toggleAll,
                onToggleOther = viewModel::toggleOther,
                onAdd = viewModel::add,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** Adding the beans of a shop in the given [state]. */
@Composable
internal fun ShopImportScreen(
    state: ShopImportUiState,
    address: TextFieldState,
    roasterName: TextFieldState,
    actions: ShopImportActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.import_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = { if (state.shop != null) AddBar(state, actions) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item(key = "address") { Address(state, address, actions) }
            state.shop?.let { shop ->
                item(key = "shop") { Shop(shop, state, roasterName, actions) }
                products(state, actions)
            }
        }
    }
}

@Composable
private fun AddBar(state: ShopImportUiState, actions: ShopImportActions) {
    val count = state.chosen.size
    SaveBar(
        SaveStatus(state.canAdd, state.isAdding, state.addError),
        notSaved = stringResource(Res.string.import_not_added),
        onSave = actions.onAdd,
        onLogin = actions.onLogin,
        label =
            if (count == 0) stringResource(Res.string.import_choose)
            else pluralStringResource(Res.plurals.import_add, count, count),
    )
}

@Composable
private fun Section(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
    ) {
        content()
    }
}

@Composable
private fun Address(state: ShopImportUiState, address: TextFieldState, actions: ShopImportActions) {
    Section {
        Muted(stringResource(Res.string.import_hint))
        TazzaTextField(
            address,
            stringResource(Res.string.import_address),
            placeholder = "roaster.com/collections/coffee",
            enabled = state.canEdit,
            keyboardOptions =
                KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
        )
        state.readError?.let { error ->
            ErrorText(error)
            if (error == ErrorMessage.LoginExpired) {
                TextButton(actions.onLogin) { Text(stringResource(Res.string.log_in)) }
            }
        }
        SubmitButton(
            stringResource(Res.string.import_read),
            actions.onRead,
            enabled = state.canRead,
            inProgress = state.isReading,
        )
    }
}

@Composable
private fun Shop(
    shop: ShopImport,
    state: ShopImportUiState,
    roasterName: TextFieldState,
    actions: ShopImportActions,
) {
    Section {
        TazzaTextField(
            roasterName,
            stringResource(Res.string.label_roaster),
            enabled = state.canEdit,
        )
        // It is about the name that the shop has, so not after another is typed.
        if (shop.hasRoaster && roasterName.text.contentEquals(shop.roasterName)) {
            Muted(stringResource(Res.string.import_existing_roaster))
        }
        if (!shop.isComplete) Muted(stringResource(Res.string.import_incomplete))
        if (shop.products.none { it.isCoffee }) Muted(stringResource(Res.string.import_no_coffee))
        if (state.chosen.size == MAX_CHOSEN) {
            Muted(stringResource(Res.string.import_limit, MAX_CHOSEN))
        }
        if (state.all.isNotEmpty()) {
            TextButton(actions.onToggleAll, enabled = state.canEdit) {
                val hasAll = state.chosen.containsAll(state.all)
                Text(stringResource(if (hasAll) Res.string.import_none else Res.string.import_all))
            }
        }
    }
}

private fun LazyListScope.products(state: ShopImportUiState, actions: ShopImportActions) {
    items(state.products, key = { it.bean.id.value }) { product ->
        ProductRow(
            product,
            isChosen = product.bean.id in state.chosen,
            enabled = state.canChoose(product),
            onToggle = { actions.onToggle(product.bean.id) },
        )
    }
    if (state.otherCount > 0) {
        item(key = "other") {
            TextButton(
                actions.onToggleOther,
                Modifier.padding(horizontal = TazzaTheme.spacing.lg),
                enabled = state.canEdit,
            ) {
                val count = state.otherCount
                Text(
                    if (state.showsOther) stringResource(Res.string.import_other_hide)
                    else pluralStringResource(Res.plurals.import_other_show, count, count)
                )
            }
        }
    }
}

@Composable
private fun ProductRow(
    product: ShopProduct,
    isChosen: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val bean = product.bean
    CatalogRow(
        name = bean.name,
        // The whole row is the checkbox.
        modifier = Modifier.toggleable(isChosen, enabled, Role.Checkbox) { onToggle() },
        facts = {
            bean.originText()?.let { Muted(it) }
            if (bean.flavorNotes.isNotEmpty()) Muted(bean.flavorNotes.joinToString(", "))
            BeanRoast(bean)
        },
        picture = { Checkbox(isChosen, onCheckedChange = null, enabled = enabled) },
    ) {
        if (product.isInCatalog) {
            StatusPill(stringResource(Res.string.import_in_catalog), PillTone.Ok)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ShopImportPreview() {
    val chosen = setOf(sampleShop.products.first().bean.id)
    val state =
        ShopImportUiState(hasAddress = true, sampleShop, hasRoasterName = true, chosen = chosen)
    TazzaTheme {
        ShopImportScreen(
            state,
            TextFieldState("kiln.example"),
            TextFieldState(sampleShop.roasterName),
            ShopImportActions(),
        )
    }
}

@PreviewLightDark
@Composable
private fun ShopImportErrorPreview() {
    val state = ShopImportUiState(hasAddress = true, readError = ErrorMessage.ShopUnavailable)
    TazzaTheme {
        ShopImportScreen(
            state,
            TextFieldState("kiln.example"),
            TextFieldState(),
            ShopImportActions(),
        )
    }
}

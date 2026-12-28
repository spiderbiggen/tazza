package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaAccountButton
import com.spiderbiggen.tazza.design.components.TazzaAddButton
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.ReadableWidth
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.preview.sampleCatalog
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.account_title
import com.spiderbiggen.tazza.presentation.resources.catalog_title
import com.spiderbiggen.tazza.presentation.resources.retry
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Where the catalog leads. What needs a login gets whether this device has one. What is null is not
 * offered.
 */
internal class CatalogLinks(
    val onBeanClick: (BeanId) -> Unit = {},
    /** Gets what the catalog shows, so what the user probably wants to add. */
    val onAdd: (CatalogType, isLoggedIn: Boolean) -> Unit = { _, _ -> },
    val onAddBag: ((BeanId, isLoggedIn: Boolean) -> Unit)? = null,
    /** Gets a scanned barcode that no bean has. */
    val onUnknownBarcode: (String, isLoggedIn: Boolean) -> Unit = { _, _ -> },
    /** Gets the id of the model. */
    val onAddGear: ((GearKind, String, isLoggedIn: Boolean) -> Unit)? = null,
    /** Gets the id of a row that the user may change. */
    val onEdit: (CatalogKind, String) -> Unit = { _, _ -> },
    val onAccount: (() -> Unit)? = null,
)

/** What the user can do on the catalog screen. What is null is not offered. */
internal class CatalogActions(
    val onBeanClick: (BeanId) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onAddBag: ((BeanId) -> Unit)? = {},
    val onAddGear: ((GearKind, String) -> Unit)? = { _, _ -> },
    val onEdit: (CatalogKind, String) -> Unit = { _, _ -> },
    val onSelect: ((CatalogSelection) -> CatalogSelection) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onScanned: (String) -> Unit = {},
    val onAccount: (() -> Unit)? = null,
)

/** The shared catalog, connected to its [viewModel] and at most [maxWidth] wide. */
@Composable
internal fun CatalogScreen(
    links: CatalogLinks,
    maxWidth: Dp,
    viewModel: CatalogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    fun withLogin(open: (Boolean) -> Unit) {
        scope.launch { open(viewModel.isLoggedIn()) }
    }
    fun addBagOf(barcode: String) {
        when (val found = viewModel.find(barcode)) {
            is FoundBarcode.OneBean ->
                links.onAddBag?.let { addBag -> withLogin { addBag(found.id, it) } }
                    ?: links.onBeanClick(found.id)
            FoundBarcode.Unknown -> withLogin { links.onUnknownBarcode(barcode, it) }
            FoundBarcode.SeveralBeans -> Unit
        }
    }
    CatalogScreen(
        state = state,
        search = viewModel.search,
        actions =
            CatalogActions(
                onBeanClick = links.onBeanClick,
                onAdd = { withLogin { links.onAdd(state.selection.type, it) } },
                onAddBag = links.onAddBag?.let { addBag -> { id -> withLogin { addBag(id, it) } } },
                onAddGear =
                    links.onAddGear?.let { addGear ->
                        { kind, id -> withLogin { addGear(kind, id, it) } }
                    },
                onEdit = links.onEdit,
                onSelect = viewModel::select,
                onRetry = viewModel::retry,
                onScanned = ::addBagOf,
                onAccount = links.onAccount,
            ),
        maxWidth = maxWidth,
    )
}

/** The shared catalog in the given [state]. */
@Composable
internal fun CatalogScreen(
    state: CatalogUiState,
    search: TextFieldState,
    actions: CatalogActions,
    modifier: Modifier = Modifier,
    maxWidth: Dp = ReadableWidth,
) {
    TazzaScreen(
        title = {
            ScreenTitle(Res.string.catalog_title)
        },
        modifier = modifier,
        maxWidth = maxWidth,
        actions = {
            TazzaAddButton(actions.onAdd, state.selection.type.addLabel())
            actions.onAccount?.let {
                TazzaAccountButton(it, stringResource(Res.string.account_title))
            }
        },
    ) { padding ->
        when (val content = state.content) {
            CatalogContent.Loading -> LoadingState(Modifier.padding(padding))
            is CatalogContent.Failed ->
                ErrorState(
                    message = content.message,
                    actionLabel = stringResource(Res.string.retry),
                    onAction = actions.onRetry,
                    modifier = Modifier.padding(padding),
                )
            is CatalogContent.Loaded ->
                CatalogList(
                    content,
                    state.selection,
                    search,
                    actions,
                    Modifier.fillMaxWidth().padding(padding),
                )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CatalogPreview() {
    TazzaTheme {
        CatalogScreen(CatalogUiState(content = sampleCatalog), TextFieldState(), CatalogActions())
    }
}

@PreviewLightDark
@Composable
private fun CatalogBeansPreview() {
    val selection = CatalogSelection(type = CatalogType.Beans, roast = RoastGroup.Light)
    TazzaTheme {
        CatalogScreen(CatalogUiState(selection, sampleCatalog), TextFieldState(), CatalogActions())
    }
}

@PreviewLightDark
@Composable
private fun CatalogNothingFoundPreview() {
    val selection = CatalogSelection("tea")
    val content = CatalogContent.Loaded(CatalogMatches(isEmpty = true))
    TazzaTheme {
        CatalogScreen(
            CatalogUiState(selection, content),
            TextFieldState(selection.query),
            CatalogActions(),
        )
    }
}

@PreviewLightDark
@Composable
private fun CatalogErrorPreview() {
    val content = CatalogContent.Failed(ErrorMessage.Unavailable)
    TazzaTheme {
        CatalogScreen(CatalogUiState(content = content), TextFieldState(), CatalogActions())
    }
}

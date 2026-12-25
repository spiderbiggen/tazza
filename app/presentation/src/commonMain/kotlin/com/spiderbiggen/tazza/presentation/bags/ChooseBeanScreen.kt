package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaAddButton
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.catalog.CatalogActions
import com.spiderbiggen.tazza.presentation.catalog.CatalogBeanRow
import com.spiderbiggen.tazza.presentation.catalog.CatalogContent
import com.spiderbiggen.tazza.presentation.catalog.CatalogMatches
import com.spiderbiggen.tazza.presentation.catalog.CatalogSearch
import com.spiderbiggen.tazza.presentation.catalog.CatalogViewModel
import com.spiderbiggen.tazza.presentation.catalog.FoundBarcode
import com.spiderbiggen.tazza.presentation.catalog.Incomplete
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowDivider
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleCatalog
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bean_title
import com.spiderbiggen.tazza.presentation.resources.bags_choose_bean
import com.spiderbiggen.tazza.presentation.resources.beans_empty
import com.spiderbiggen.tazza.presentation.resources.beans_search
import com.spiderbiggen.tazza.presentation.resources.catalog_no_match
import com.spiderbiggen.tazza.presentation.resources.retry
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the choice of a bean can ask for. */
internal class ChooseBeanActions(
    val onBack: () -> Unit = {},
    val onChoose: (BeanId) -> Unit = {},
    val onNewBean: () -> Unit = {},
    val onScanned: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
)

/**
 * The choice of the bean to add a bag of, from the catalog of its [viewModel]. [onNewBean] is for
 * one that is not there yet, with the name when nothing matches it, and [onUnknownBarcode] for a
 * scanned one.
 */
@Composable
internal fun ChooseBeanScreen(
    onBack: () -> Unit,
    onChoose: (BeanId) -> Unit,
    onNewBean: (name: String?) -> Unit,
    onUnknownBarcode: (String) -> Unit,
    viewModel: CatalogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChooseBeanScreen(
        state.content,
        viewModel.search,
        ChooseBeanActions(
            onBack = onBack,
            onChoose = onChoose,
            onNewBean = {
                val matches = (state.content as? CatalogContent.Loaded)?.matches
                val query = viewModel.search.text.trim().toString()
                // Without a letter it is a typed barcode.
                onNewBean(
                    query.takeIf { matches?.beans?.isEmpty() == true && it.any(Char::isLetter) }
                )
            },
            onScanned = { barcode ->
                when (val found = viewModel.find(barcode)) {
                    is FoundBarcode.OneBean -> onChoose(found.id)
                    FoundBarcode.Unknown -> onUnknownBarcode(barcode)
                    // They are what is searched for now.
                    FoundBarcode.SeveralBeans -> Unit
                }
            },
            onRetry = viewModel::retry,
        ),
    )
}

/** The choice of a bean from this [content]. */
@Composable
internal fun ChooseBeanScreen(
    content: CatalogContent,
    search: TextFieldState,
    actions: ChooseBeanActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = { ScreenTitle(Res.string.bags_choose_bean) },
        modifier = modifier,
        onBack = actions.onBack,
        actions = {
            TazzaAddButton(actions.onNewBean, stringResource(Res.string.add_bean_title))
        },
    ) { padding ->
        when (content) {
            CatalogContent.Loading -> LoadingState(Modifier.padding(padding))
            is CatalogContent.Failed ->
                ErrorState(
                    message = content.message,
                    actionLabel = stringResource(Res.string.retry),
                    onAction = actions.onRetry,
                    modifier = Modifier.padding(padding),
                )
            is CatalogContent.Loaded ->
                BeanChoices(content, search, actions, Modifier.padding(padding))
        }
    }
}

@Composable
private fun BeanChoices(
    content: CatalogContent.Loaded,
    search: TextFieldState,
    actions: ChooseBeanActions,
    modifier: Modifier = Modifier,
) {
    val beans = content.matches.beans
    val rowActions = CatalogActions(onBeanClick = actions.onChoose, onAddBag = null)
    LazyColumn(modifier.fillMaxSize()) {
        item(key = "search") {
            CatalogSearch(
                search,
                stringResource(Res.string.beans_search),
                actions.onScanned,
                Modifier.fillMaxWidth().padding(horizontal = TazzaTheme.spacing.lg),
            )
        }
        if (content.isIncomplete) item(key = "incomplete") { Incomplete(actions.onRetry) }
        if (beans.isEmpty()) {
            item(key = "nothing") { NoBean(search.text.trim().toString(), actions.onNewBean) }
        }
        itemsIndexed(beans, key = { _, row -> row.item.bean.id.value }) { index, row ->
            if (index > 0) RowDivider()
            CatalogBeanRow(row, rowActions)
        }
    }
}

@Composable
private fun NoBean(query: String, onNewBean: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(TazzaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Muted(
            if (query.isEmpty()) stringResource(Res.string.beans_empty)
            else stringResource(Res.string.catalog_no_match, query)
        )
        Button(onNewBean) { Text(stringResource(Res.string.add_bean_title)) }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ChooseBeanPreview() {
    TazzaTheme { ChooseBeanScreen(sampleCatalog, TextFieldState(), ChooseBeanActions()) }
}

@PreviewLightDark
@Composable
private fun ChooseBeanNoMatchPreview() {
    val content = CatalogContent.Loaded(CatalogMatches())
    TazzaTheme { ChooseBeanScreen(content, TextFieldState("tea"), ChooseBeanActions()) }
}

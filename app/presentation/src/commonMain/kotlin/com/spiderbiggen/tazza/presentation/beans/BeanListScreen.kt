package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RoastMeter
import com.spiderbiggen.tazza.design.components.TazzaAddButton
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.preview.sampleBeans
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bean
import com.spiderbiggen.tazza.presentation.resources.beans_empty
import com.spiderbiggen.tazza.presentation.resources.beans_title
import com.spiderbiggen.tazza.presentation.resources.retry
import com.spiderbiggen.tazza.presentation.resources.roast_description
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The list of all beans, connected to its view model. "Add bean" calls [onAddBean], or
 * [onLoginToAddBean] when the user has to log in first.
 */
@Composable
internal fun BeanListScreen(
    onBeanClick: (BeanId) -> Unit,
    onAddBean: () -> Unit,
    onLoginToAddBean: () -> Unit,
    viewModel: BeanListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    BeanListScreen(
        state = state,
        onBeanClick = onBeanClick,
        onAddBean = {
            scope.launch { if (viewModel.isLoggedIn()) onAddBean() else onLoginToAddBean() }
        },
        onRetry = viewModel::retry,
    )
}

/** The list of all beans in the given [state]. */
@Composable
internal fun BeanListScreen(
    state: BeanListUiState,
    onBeanClick: (BeanId) -> Unit,
    onAddBean: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.beans_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        actions = { TazzaAddButton(onAddBean, stringResource(Res.string.add_bean)) },
    ) { padding ->
        when (state) {
            BeanListUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BeanListUiState.Error ->
                ErrorState(
                    message = state.message,
                    actionLabel = stringResource(Res.string.retry),
                    onAction = onRetry,
                    modifier = Modifier.padding(padding),
                )
            is BeanListUiState.Content ->
                if (state.beans.isEmpty()) {
                    MessageState(
                        stringResource(Res.string.beans_empty),
                        Modifier.padding(padding),
                    ) {
                        Button(onAddBean) { Text(stringResource(Res.string.add_bean)) }
                    }
                } else {
                    BeanRows(state.beans, onBeanClick, padding)
                }
        }
    }
}

@Composable
private fun BeanRows(
    beans: ImmutableList<BeanWithRoaster>,
    onBeanClick: (BeanId) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        itemsIndexed(beans, key = { _, item -> item.bean.id.value }) { index, item ->
            if (index > 0) {
                HorizontalDivider(Modifier.padding(horizontal = TazzaTheme.spacing.lg))
            }
            BeanRow(item, onClick = { onBeanClick(item.bean.id) })
        }
    }
}

@Composable
private fun BeanRow(item: BeanWithRoaster, onClick: () -> Unit) {
    val bean = item.bean
    val source = listOfNotNull(item.roasterName, bean.originText()).joinToString(" \u00B7 ")
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md)
    ) {
        Text(
            bean.name,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
        )
        if (source.isNotEmpty()) {
            Text(source, color = muted, style = MaterialTheme.typography.bodyMedium)
        }
        if (bean.flavorNotes.isNotEmpty()) {
            Text(
                bean.flavorNotes.joinToString(", "),
                color = muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        bean.roastLevel?.let { roast ->
            RoastMeter(
                roast = roast.toRoastShade(),
                contentDescription = stringResource(Res.string.roast_description, roast.label()),
                modifier = Modifier.padding(top = TazzaTheme.spacing.sm),
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BeanListPreview() {
    TazzaTheme {
        BeanListScreen(BeanListUiState.Content(sampleBeans.toImmutableList()), {}, {}, {})
    }
}

@PreviewLightDark
@Composable
private fun BeanListEmptyPreview() {
    TazzaTheme { BeanListScreen(BeanListUiState.Content(persistentListOf()), {}, {}, {}) }
}

@PreviewLightDark
@Composable
private fun BeanListErrorPreview() {
    TazzaTheme { BeanListScreen(BeanListUiState.Error(ErrorMessage.Unavailable), {}, {}, {}) }
}

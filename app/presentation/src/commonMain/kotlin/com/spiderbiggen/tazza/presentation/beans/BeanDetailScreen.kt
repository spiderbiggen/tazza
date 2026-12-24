package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaEditButton
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.brews.brewHistory
import com.spiderbiggen.tazza.presentation.components.BottomActionBar
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.twoDialNudge
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bag
import com.spiderbiggen.tazza.presentation.resources.edit_bean
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.log_brew
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * One bean's facts and the user's brews of it, connected to its [viewModel]. "Log brew" calls
 * [onLogBrew] and "Add bag" calls [onAddBag], with whether the user is logged in. [onLogin] is for
 * a login that the server no longer accepts, and [onEdit] is offered to who may change the bean.
 */
@Composable
internal fun BeanDetailScreen(
    viewModel: BeanDetailViewModel,
    onBack: () -> Unit,
    onLogBrew: (isLoggedIn: Boolean) -> Unit,
    onOpenBrew: (Brew) -> Unit,
    onAddBag: (isLoggedIn: Boolean) -> Unit,
    onLogin: () -> Unit,
    onEdit: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brews by viewModel.brews.collectAsStateWithLifecycle()
    val canChange by viewModel.canChange.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    BeanDetailScreen(
        state = state,
        brews = brews,
        actions =
            BeanDetailActions(
                onBack = onBack,
                onRetry = viewModel::retry,
                onLogBrew = { scope.launch { onLogBrew(viewModel.isLoggedIn()) } },
                onAddBag = { scope.launch { onAddBag(viewModel.isLoggedIn()) } },
                onRetryBrews = viewModel::loadBrews,
                onOpenBrew = onOpenBrew,
                onLogin = onLogin,
                onEdit = onEdit.takeIf { canChange },
            ),
    )
}

/** What the bean detail screen can ask for. */
internal class BeanDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogBrew: () -> Unit = {},
    val onAddBag: () -> Unit = {},
    val onRetryBrews: () -> Unit = {},
    val onOpenBrew: (Brew) -> Unit = {},
    val onLogin: () -> Unit = {},
    /** Null when the user may not change the bean. */
    val onEdit: (() -> Unit)? = null,
)

/** One bean's facts and [brews] in the given [state]. */
@Composable
internal fun BeanDetailScreen(
    state: BeanDetailUiState,
    brews: BrewsUiState,
    actions: BeanDetailActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            (state as? BeanDetailUiState.Content)?.detail?.roasterName?.let { RoasterTitle(it) }
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        actions = {
            if (actions.onEdit != null) {
                TazzaEditButton(actions.onEdit, stringResource(Res.string.edit_bean))
            }
        },
        bottomBar = { if (state is BeanDetailUiState.Content) BeanActionBar(actions) },
    ) { padding ->
        when (state) {
            BeanDetailUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BeanDetailUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is BeanDetailUiState.Content ->
                LazyColumn(
                    Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(TazzaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
                ) {
                    item(key = "facts") { BeanFacts(state.detail) }
                    brewHistory(
                        brews,
                        ErrorActions(actions.onRetryBrews, actions.onLogin, actions.onBack),
                        actions.onOpenBrew,
                    )
                }
        }
    }
}

@Composable
private fun BeanActionBar(actions: BeanDetailActions) {
    BottomActionBar {
        Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            FilledTonalButton(actions.onAddBag, Modifier.weight(1f)) {
                Text(stringResource(Res.string.add_bag))
            }
            Button(actions.onLogBrew, Modifier.weight(1f)) {
                Text(stringResource(Res.string.log_brew))
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BeanDetailPreview() {
    val brews = BrewsUiState.Content(persistentListOf(fullBrew, minimalBrew), twoDialNudge)
    TazzaTheme {
        BeanDetailScreen(
            BeanDetailUiState.Content(completeDetail),
            brews,
            BeanDetailActions(onEdit = {}),
        )
    }
}

@PreviewLightDark
@Composable
private fun BeanDetailNameOnlyPreview() {
    val detail = BeanDetail(nameOnlyBean, roasterName = null, flavorTagNames = emptyList())
    val brews = BrewsUiState.Error(ErrorMessage.Unavailable)
    TazzaTheme { BeanDetailScreen(BeanDetailUiState.Content(detail), brews, BeanDetailActions()) }
}

@PreviewLightDark
@Composable
private fun BeanDetailNotFoundPreview() {
    val state = BeanDetailUiState.Error(ErrorMessage.BeanNotFound)
    TazzaTheme { BeanDetailScreen(state, BrewsUiState.LoggedOut, BeanDetailActions()) }
}

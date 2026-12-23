package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaAddButton
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.usecases.Bags
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleBags
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bag
import com.spiderbiggen.tazza.presentation.resources.bags_choose_bean
import com.spiderbiggen.tazza.presentation.resources.bags_finished
import com.spiderbiggen.tazza.presentation.resources.bags_logged_out
import com.spiderbiggen.tazza.presentation.resources.bags_open
import com.spiderbiggen.tazza.presentation.resources.bags_open_empty
import com.spiderbiggen.tazza.presentation.resources.bags_title
import com.spiderbiggen.tazza.presentation.resources.log_in
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What My bags can ask for. */
internal class BagListActions(
    val onBagClick: (BagId) -> Unit = {},
    val onChooseBean: () -> Unit = {},
    val onBuyAgain: (BeanId) -> Unit = {},
    val onLogin: () -> Unit = {},
)

/** The user's bags, connected to their [viewModel]. */
@Composable
internal fun BagListScreen(
    actions: BagListActions,
    viewModel: BagListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BagListScreen(state, actions, onRetry = viewModel::load)
}

/** The user's bags in the given [state]. */
@Composable
internal fun BagListScreen(
    state: BagListUiState,
    actions: BagListActions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.bags_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        actions = {
            if (state is BagListUiState.Content) {
                TazzaAddButton(actions.onChooseBean, stringResource(Res.string.add_bag))
            }
        },
    ) { padding ->
        when (state) {
            BagListUiState.Loading -> LoadingState(Modifier.padding(padding))
            BagListUiState.LoggedOut ->
                MessageState(
                    stringResource(Res.string.bags_logged_out),
                    Modifier.padding(padding),
                ) {
                    Button(actions.onLogin) { Text(stringResource(Res.string.log_in)) }
                }
            is BagListUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(onRetry, actions.onLogin, onBack = {}),
                    Modifier.padding(padding),
                )
            is BagListUiState.Content -> BagTabs(state, actions, Modifier.padding(padding))
        }
    }
}

/** The open or the finished bags, whichever is chosen. */
@Composable
private fun BagTabs(
    state: BagListUiState.Content,
    actions: BagListActions,
    modifier: Modifier = Modifier,
) {
    val bags = state.bags
    var showsFinished by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        FlowRow(
            Modifier.padding(horizontal = TazzaTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        ) {
            TazzaFilterChip(
                selected = !showsFinished,
                onClick = { showsFinished = false },
                label = stringResource(Res.string.bags_open, bags.open.size),
            )
            TazzaFilterChip(
                selected = showsFinished,
                onClick = { showsFinished = true },
                label =
                    stringResource(Res.string.bags_finished, bags.finished.sumOf { it.bags.size }),
            )
        }
        when {
            showsFinished -> FinishedBags(bags.finished, actions)
            bags.open.isEmpty() ->
                MessageState(stringResource(Res.string.bags_open_empty)) {
                    Button(actions.onChooseBean) {
                        Text(stringResource(Res.string.bags_choose_bean))
                    }
                }
            else -> OpenBags(bags.open, state.today, actions.onBagClick)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BagListPreview() {
    TazzaTheme {
        BagListScreen(BagListUiState.Content(sampleBags, sampleToday), BagListActions(), {})
    }
}

@PreviewLightDark
@Composable
private fun BagListEmptyPreview() {
    val state = BagListUiState.Content(Bags(emptyList(), emptyList()), sampleToday)
    TazzaTheme { BagListScreen(state, BagListActions(), {}) }
}

@PreviewLightDark
@Composable
private fun BagListLoggedOutPreview() {
    TazzaTheme { BagListScreen(BagListUiState.LoggedOut, BagListActions(), {}) }
}

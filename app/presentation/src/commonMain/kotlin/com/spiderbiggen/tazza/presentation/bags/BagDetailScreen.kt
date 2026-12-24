package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.beans.BeanFacts
import com.spiderbiggen.tazza.presentation.beans.RoasterTitle
import com.spiderbiggen.tazza.presentation.brews.brewHistory
import com.spiderbiggen.tazza.presentation.brews.toUiState
import com.spiderbiggen.tazza.presentation.components.BottomActionBar
import com.spiderbiggen.tazza.presentation.components.DeleteDialog
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.finishedDetail
import com.spiderbiggen.tazza.presentation.preview.openDetail
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_brew
import com.spiderbiggen.tazza.presentation.resources.bag_delete_consequence
import com.spiderbiggen.tazza.presentation.resources.bag_delete_question
import com.spiderbiggen.tazza.presentation.resources.bag_not_changed
import com.spiderbiggen.tazza.presentation.resources.go_back
import org.jetbrains.compose.resources.stringResource

/** What the screen of a bag can ask for. */
internal class BagDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBrew: (Bag) -> Unit = {},
    val onStartRecipe: (Recommendation) -> Unit = {},
    val onOpenBrew: (Brew) -> Unit = {},
    val onEdit: (Bag) -> Unit = {},
    val onToggleFinished: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

/** One bag, connected to its [viewModel]. Once it is deleted the screen calls [onBack]. */
@Composable
internal fun BagDetailScreen(
    viewModel: BagDetailViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onBrew: (Bag) -> Unit,
    onStartRecipe: (Recommendation) -> Unit,
    onOpenBrew: (Brew) -> Unit,
    onEdit: (Bag) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDeleted = (state as? BagDetailUiState.Content)?.isDeleted == true
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(isDeleted) { if (isDeleted) currentOnBack() }
    BagDetailScreen(
        state,
        BagDetailActions(
            onBack = onBack,
            onRetry = viewModel::load,
            onLogin = onLogin,
            onBrew = onBrew,
            onStartRecipe = onStartRecipe,
            onOpenBrew = onOpenBrew,
            onEdit = onEdit,
            onToggleFinished = viewModel::toggleFinished,
            onDelete = viewModel::delete,
        ),
    )
}

/** One bag in the given [state]. */
@Composable
internal fun BagDetailScreen(
    state: BagDetailUiState,
    actions: BagDetailActions,
    modifier: Modifier = Modifier,
) {
    val content = state as? BagDetailUiState.Content
    TazzaScreen(
        title = { content?.detail?.bean?.roasterName?.let { RoasterTitle(it) } },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            val bag = content?.detail?.bag
            if (bag != null && !bag.isFinished) {
                BottomActionBar {
                    Button({ actions.onBrew(bag) }, Modifier.fillMaxWidth(), content.canChange) {
                        Text(stringResource(Res.string.bag_brew))
                    }
                }
            }
        },
    ) { padding ->
        val errorActions = ErrorActions(actions.onRetry, actions.onLogin, actions.onBack)
        when (state) {
            BagDetailUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BagDetailUiState.Error ->
                ErrorState(state.message, errorActions, Modifier.padding(padding))
            is BagDetailUiState.Content ->
                BagContent(state, actions, errorActions, Modifier.padding(padding))
        }
    }
}

@Composable
private fun BagContent(
    state: BagDetailUiState.Content,
    actions: BagDetailActions,
    errorActions: ErrorActions,
    modifier: Modifier = Modifier,
) {
    val detail = state.detail
    var asksToDelete by rememberSaveable { mutableStateOf(false) }
    if (asksToDelete) {
        DeleteDialog(
            question = stringResource(Res.string.bag_delete_question),
            consequence = stringResource(Res.string.bag_delete_consequence),
            onDelete = actions.onDelete,
            onDismiss = { asksToDelete = false },
        )
    }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(TazzaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
    ) {
        item(key = "facts") {
            BeanFacts(detail.bean) {
                val roastedOn = detail.bag.roastedOn
                if (roastedOn != null && !detail.bag.isFinished) {
                    RestStatusPill(RestStatus.of(roastedOn, state.today))
                }
            }
        }
        item(key = "bag") {
            BagCard(detail, state.today, state.canChange, actions) { asksToDelete = true }
        }
        state.changeError?.let { error -> item(key = "error") { ChangeError(error, errorActions) } }
        if (detail.recipes.isNotEmpty() && !detail.bag.isFinished) {
            item(key = "recipes") { BagRecipesCard(detail.recipes, actions.onStartRecipe) }
        }
        brewHistory(
            detail.brews.toUiState(),
            errorActions,
            actions.onOpenBrew,
        )
    }
}

/** Says why the bag could not be changed. A login or going back helps with some reasons. */
@Composable
private fun ChangeError(message: ErrorMessage, actions: ErrorActions) {
    Column {
        ErrorText(message)
        Muted(stringResource(Res.string.bag_not_changed))
        if (message == ErrorMessage.LoginExpired || message == ErrorMessage.BagNotFound) {
            val (label, onAction) = actions.forMessage(message)
            TextButton(onAction) { Text(label) }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BagDetailPreview() {
    val state = BagDetailUiState.Content(openDetail, sampleToday)
    TazzaTheme { BagDetailScreen(state, BagDetailActions()) }
}

@PreviewLightDark
@Composable
private fun BagDetailFinishedPreview() {
    val state =
        BagDetailUiState.Content(
            finishedDetail,
            sampleToday,
            changeError = ErrorMessage.Unavailable,
        )
    TazzaTheme { BagDetailScreen(state, BagDetailActions()) }
}

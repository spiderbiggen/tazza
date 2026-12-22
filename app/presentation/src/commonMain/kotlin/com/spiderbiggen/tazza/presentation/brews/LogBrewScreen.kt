package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.BottomActionBar
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.SubmitButton
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleForm
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.preview.twoDialForm
import com.spiderbiggen.tazza.presentation.preview.twoGrindersStart
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brew_not_saved
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.log_espresso_title
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.retry
import com.spiderbiggen.tazza.presentation.resources.save
import org.jetbrains.compose.resources.stringResource

/** What the log form can ask for. */
internal class LogBrewActions(
    val onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The espresso log form, connected to its [viewModel]. [onSaved] runs once the brew is stored, and
 * [onLogin] when the server wants a new login.
 */
@Composable
internal fun LogBrewScreen(
    viewModel: LogBrewViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }
    val isSaved = (state as? LogBrewUiState.Content)?.isSaved == true
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(isSaved) { if (isSaved) currentOnSaved() }
    LogBrewScreen(
        state = state,
        actions =
            LogBrewActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onRetry = viewModel::load,
                onLogin = {
                    viewModel.clearSaveError()
                    onLogin()
                },
                onBack = onBack,
            ),
    )
}

/** The espresso log form in the given [state]. */
@Composable
internal fun LogBrewScreen(
    state: LogBrewUiState,
    actions: LogBrewActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.log_espresso_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = { if (state is LogBrewUiState.Content) SaveBar(state, actions) },
    ) { padding ->
        when (state) {
            LogBrewUiState.Loading -> LoadingState(Modifier.padding(padding))
            is LogBrewUiState.Error -> LoadError(state.message, actions, Modifier.padding(padding))
            is LogBrewUiState.Content ->
                Column(
                    // Outside the scroll, so a focused field never ends up behind the save bar.
                    Modifier.fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(TazzaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
                ) {
                    Text(state.start.beanName, style = MaterialTheme.typography.headlineSmall)
                    GrinderFields(state.start, state.form, actions.onEdit)
                    AmountFields(state.form, actions.onEdit)
                    ResultFields(state.form, actions.onEdit)
                }
        }
    }
}

@Composable
private fun LoadError(message: ErrorMessage, actions: LogBrewActions, modifier: Modifier) {
    val (label, onAction) =
        when (message) {
            ErrorMessage.LoginExpired -> Res.string.log_in to actions.onLogin
            ErrorMessage.BeanNotFound -> Res.string.go_back to actions.onBack
            else -> Res.string.retry to actions.onRetry
        }
    ErrorState(message, stringResource(label), onAction, modifier)
}

@Composable
private fun SaveBar(state: LogBrewUiState.Content, actions: LogBrewActions) {
    BottomActionBar {
        state.saveError?.let { error ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ErrorText(error)
                    Text(
                        stringResource(Res.string.brew_not_saved),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (error == ErrorMessage.LoginExpired) {
                    TextButton(actions.onLogin) { Text(stringResource(Res.string.log_in)) }
                }
            }
        }
        SubmitButton(
            label = stringResource(Res.string.save),
            onClick = actions.onSave,
            enabled = state.canSave,
            inProgress = state.isSaving,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LogBrewPreview() {
    TazzaTheme {
        LogBrewScreen(LogBrewUiState.Content(sampleStart, sampleForm), LogBrewActions())
    }
}

@PreviewLightDark
@Composable
private fun LogBrewTwoDialsPreview() {
    val state =
        LogBrewUiState.Content(
            twoGrindersStart,
            twoDialForm,
            saveError = ErrorMessage.LoginExpired,
        )
    TazzaTheme { LogBrewScreen(state, LogBrewActions()) }
}

@PreviewLightDark
@Composable
private fun LogBrewNoGrinderPreview() {
    val start = sampleStart.copy(grinders = emptyList(), selectedGrinder = null)
    TazzaTheme { LogBrewScreen(LogBrewUiState.Content(start, LogBrewForm()), LogBrewActions()) }
}

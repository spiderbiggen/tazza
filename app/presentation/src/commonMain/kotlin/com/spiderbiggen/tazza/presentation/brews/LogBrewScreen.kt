package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.DeleteButton
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.nudgedStart
import com.spiderbiggen.tazza.presentation.preview.sampleForm
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.preview.twoDialForm
import com.spiderbiggen.tazza.presentation.preview.with
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brew_not_changed
import com.spiderbiggen.tazza.presentation.resources.brew_not_saved
import com.spiderbiggen.tazza.presentation.resources.delete_brew
import com.spiderbiggen.tazza.presentation.resources.delete_brew_consequence
import com.spiderbiggen.tazza.presentation.resources.delete_brew_question
import com.spiderbiggen.tazza.presentation.resources.edit_brew_title
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.log_brew_title
import org.jetbrains.compose.resources.stringResource

/** What the log form can ask for. */
internal class LogBrewActions(
    val onEdit: ((LogBrewForm) -> LogBrewForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onAddGrinder: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The log form, connected to its [viewModel]. [onDone] runs once the brew is stored or deleted, and
 * [onLogin] when the server wants a new login. [onAddGrinder] gets the id to add a grinder with.
 */
@Composable
internal fun LogBrewScreen(
    viewModel: LogBrewViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onAddGrinder: (UserGrinderId) -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDone = (state as? LogBrewUiState.Content)?.isDone == true
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(isDone) { if (isDone) currentOnDone() }
    LogBrewScreen(
        state = state,
        texts = viewModel.texts,
        actions =
            LogBrewActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onDelete = viewModel::delete,
                onAddGrinder = { viewModel.startAddingGrinder()?.let(onAddGrinder) },
                onRetry = viewModel::load,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** The log form in the given [state], with [texts] in its text fields. */
@Composable
internal fun LogBrewScreen(
    state: LogBrewUiState,
    texts: LogBrewTexts,
    actions: LogBrewActions,
    modifier: Modifier = Modifier,
) {
    val isCorrection = (state as? LogBrewUiState.Content)?.isCorrection == true
    TazzaScreen(
        title = {
            val title = if (isCorrection) Res.string.edit_brew_title else Res.string.log_brew_title
            Text(stringResource(title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            if (state is LogBrewUiState.Content) {
                SaveBar(
                    SaveStatus(state.canSave, state.isSaving, state.saveError),
                    notSaved =
                        stringResource(
                            if (isCorrection) Res.string.brew_not_changed
                            else Res.string.brew_not_saved
                        ),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when (state) {
            LogBrewUiState.Loading -> LoadingState(Modifier.padding(padding))
            is LogBrewUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is LogBrewUiState.Content ->
                FormColumn(padding) {
                    Text(state.start.beanName, style = MaterialTheme.typography.headlineSmall)
                    val editor = FormEditor(state.form, texts, state.canEdit, actions.onEdit)
                    BagField(state.start.bags, editor)
                    MethodFields(state.start, editor)
                    GrinderFields(state.start, editor, actions.onAddGrinder)
                    state.grinderError?.let { GrinderError(it, actions) }
                    AmountFields(state.form.method(state.start), editor)
                    ResultFields(editor)
                    if (isCorrection) {
                        DeleteButton(
                            label = stringResource(Res.string.delete_brew),
                            question = stringResource(Res.string.delete_brew_question),
                            consequence = stringResource(Res.string.delete_brew_consequence),
                            enabled = state.canEdit,
                            onDelete = actions.onDelete,
                        )
                    }
                }
        }
    }
}

/** Says that the grinder the user added could not be loaded, with what helps. */
@Composable
private fun GrinderError(message: ErrorMessage, actions: LogBrewActions) {
    val (label, onAction) =
        ErrorActions(actions.onRetry, actions.onLogin, actions.onBack).forMessage(message)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ErrorText(message, Modifier.weight(1f))
        TextButton(onAction) { Text(label) }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LogBrewPreview() {
    TazzaTheme {
        LogBrewScreen(
            LogBrewUiState.Content(sampleStart, sampleForm),
            LogBrewTexts(sampleForm),
            LogBrewActions(),
        )
    }
}

@PreviewLightDark
@Composable
private fun LogBrewTwoDialsPreview() {
    val state =
        LogBrewUiState.Content(
            nudgedStart,
            twoDialForm,
            saveError = ErrorMessage.LoginExpired,
        )
    TazzaTheme { LogBrewScreen(state, LogBrewTexts(twoDialForm), LogBrewActions()) }
}

@PreviewLightDark
@Composable
private fun LogBrewNoGrinderPreview() {
    val start = sampleStart.with(grinders = emptyList(), selectedGrinder = null)
    val state = LogBrewUiState.Content(start, LogBrewForm())
    TazzaTheme { LogBrewScreen(state, LogBrewTexts(), LogBrewActions()) }
}

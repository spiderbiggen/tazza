package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.presentation.components.DeleteButton
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.gear.label
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_method
import com.spiderbiggen.tazza.presentation.resources.delete_method
import com.spiderbiggen.tazza.presentation.resources.delete_method_consequence
import com.spiderbiggen.tazza.presentation.resources.delete_method_question
import com.spiderbiggen.tazza.presentation.resources.edit_method
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.label_name
import com.spiderbiggen.tazza.presentation.resources.label_type
import com.spiderbiggen.tazza.presentation.resources.method_not_saved
import org.jetbrains.compose.resources.stringResource

/** What the form for an own method can ask for. */
internal class MethodFormActions(
    val onChoose: (MethodCategory) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The form for an own method, connected to its [viewModel]. [onDone] runs once it is sent. */
@Composable
internal fun MethodFormScreen(
    viewModel: MethodFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(state.status) { if (state.status == SendStatus.Done) currentOnDone() }
    MethodFormScreen(
        state,
        viewModel.name,
        MethodFormActions(
            onChoose = viewModel::choose,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
            onRetry = viewModel::load,
            onLogin = onLogin,
            onBack = onBack,
        ),
    )
}

/** The form for an own method in the given [state], with the [name] that is typed. */
@Composable
internal fun MethodFormScreen(
    state: MethodFormUiState,
    name: TextFieldState,
    actions: MethodFormActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            val title = if (state.isNew) Res.string.add_method else Res.string.edit_method
            Text(stringResource(title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            if (state.isLoaded) {
                val isComplete = name.text.isNotBlank() && state.category != null
                SaveBar(
                    SaveStatus(
                        state.canEdit && isComplete,
                        state.status == SendStatus.Sending,
                        (state.status as? SendStatus.Failed)?.message,
                    ),
                    notSaved = stringResource(Res.string.method_not_saved),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when {
            state.isLoaded -> MethodFields(state, name, actions, padding)
            state.loadError == null -> LoadingState(Modifier.padding(padding))
            else ->
                ErrorState(
                    state.loadError,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun MethodFields(
    state: MethodFormUiState,
    name: TextFieldState,
    actions: MethodFormActions,
    padding: PaddingValues,
) {
    FormColumn(padding) {
        WordsField(name, Res.string.label_name, state.canEdit)
        Labelled(stringResource(Res.string.label_type)) {
            Options(
                MethodCategory.entries,
                state.category,
                { it.label() },
                state.canEdit,
                actions.onChoose,
            )
        }
        if (!state.isNew) {
            DeleteButton(
                label = stringResource(Res.string.delete_method),
                question = stringResource(Res.string.delete_method_question),
                consequence = stringResource(Res.string.delete_method_consequence),
                enabled = state.canEdit,
                onDelete = actions.onDelete,
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MethodFormPreview() {
    val state = MethodFormUiState(isNew = false, isLoaded = true, category = MethodCategory.Other)
    TazzaTheme { MethodFormScreen(state, TextFieldState("Moka pot"), MethodFormActions()) }
}

package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.DeleteDialog
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleGearModels
import com.spiderbiggen.tazza.presentation.preview.storedGrinder
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_brewer_title
import com.spiderbiggen.tazza.presentation.resources.add_grinder_title
import com.spiderbiggen.tazza.presentation.resources.brewer_not_changed
import com.spiderbiggen.tazza.presentation.resources.brewer_not_saved
import com.spiderbiggen.tazza.presentation.resources.delete_brewer
import com.spiderbiggen.tazza.presentation.resources.delete_brewer_question
import com.spiderbiggen.tazza.presentation.resources.delete_grinder
import com.spiderbiggen.tazza.presentation.resources.delete_grinder_question
import com.spiderbiggen.tazza.presentation.resources.edit_brewer_title
import com.spiderbiggen.tazza.presentation.resources.edit_grinder_title
import com.spiderbiggen.tazza.presentation.resources.gear_delete_consequence
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.grinder_not_changed
import com.spiderbiggen.tazza.presentation.resources.grinder_not_saved
import com.spiderbiggen.tazza.presentation.resources.label_nickname
import com.spiderbiggen.tazza.presentation.resources.label_notes
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the gear form can ask for. */
internal class GearFormActions(
    val onEdit: ((GearForm) -> GearForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The form for own gear, connected to its [viewModel]. [onDone] runs once it is stored or deleted,
 * and [onLogin] when the server wants a new login.
 */
@Composable
internal fun GearFormScreen(
    viewModel: GearFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(state.isDone) { if (state.isDone) currentOnDone() }
    GearFormScreen(
        state = state,
        texts = viewModel.texts,
        actions =
            GearFormActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onDelete = viewModel::delete,
                onRetry = viewModel::load,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** The form for own gear in the given [state], with [texts] in its text fields. */
@Composable
internal fun GearFormScreen(
    state: GearFormUiState,
    texts: GearTexts,
    actions: GearFormActions,
    modifier: Modifier = Modifier,
) {
    val labels = GearLabels.of(state)
    // Without its stored values there is nothing to correct.
    val hasForm = state.isNew || state.models is Choices.Loaded
    TazzaScreen(
        title = { Text(stringResource(labels.title), Modifier.semantics { heading() }) },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            if (hasForm) {
                SaveBar(
                    SaveStatus(state.canSave, state.isSending, state.sendError),
                    notSaved = stringResource(labels.notSaved),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when (val models = state.models) {
            is Choices.Failed if !hasForm ->
                ErrorState(
                    models.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            Choices.Loading if !hasForm -> LoadingState(Modifier.padding(padding))
            else -> GearFields(state, texts, actions, padding)
        }
    }
}

@Composable
private fun GearFields(
    state: GearFormUiState,
    texts: GearTexts,
    actions: GearFormActions,
    padding: PaddingValues,
) {
    FormColumn(padding) {
        ModelField(state, actions)
        TazzaTextField(
            state = texts.nickname,
            label = stringResource(Res.string.label_nickname),
            enabled = state.canEdit,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
        )
        TazzaTextField(
            state = texts.notes,
            label = stringResource(Res.string.label_notes),
            enabled = state.canEdit,
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (!state.isNew) {
            if (state.kind == GearKind.Grinder) BurrsField(state, actions)
            DeleteButton(GearLabels.of(state), state.canEdit, actions.onDelete)
        }
    }
}

/** Deletes the gear after the user confirms it. */
@Composable
private fun DeleteButton(labels: GearLabels, enabled: Boolean, onDelete: () -> Unit) {
    var asks by rememberSaveable { mutableStateOf(false) }
    if (asks) {
        DeleteDialog(
            question = stringResource(labels.deleteQuestion),
            consequence = stringResource(Res.string.gear_delete_consequence),
            onDelete = onDelete,
            onDismiss = { asks = false },
        )
    }
    TextButton(
        onClick = { asks = true },
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        Text(stringResource(labels.delete))
    }
}

/** The texts that name the kind of gear. */
private class GearLabels(
    val title: StringResource,
    val notSaved: StringResource,
    val delete: StringResource,
    val deleteQuestion: StringResource,
) {
    companion object {
        fun of(state: GearFormUiState): GearLabels =
            when (state.kind) {
                GearKind.Grinder ->
                    GearLabels(
                        if (state.isNew) Res.string.add_grinder_title
                        else Res.string.edit_grinder_title,
                        if (state.isNew) Res.string.grinder_not_saved
                        else Res.string.grinder_not_changed,
                        Res.string.delete_grinder,
                        Res.string.delete_grinder_question,
                    )
                GearKind.Brewer ->
                    GearLabels(
                        if (state.isNew) Res.string.add_brewer_title
                        else Res.string.edit_brewer_title,
                        if (state.isNew) Res.string.brewer_not_saved
                        else Res.string.brewer_not_changed,
                        Res.string.delete_brewer,
                        Res.string.delete_brewer_question,
                    )
            }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun NewGrinderPreview() {
    val form = GearForm(sampleGearModels.first().id, nickname = "Kitchen")
    val state =
        GearFormUiState(GearKind.Grinder, form = form, models = Choices.Loaded(sampleGearModels))
    TazzaTheme { GearFormScreen(state, GearTexts(form), GearFormActions()) }
}

@PreviewLightDark
@Composable
private fun EditGrinderPreview() {
    val form = GearForm(isStarted = false).startedFrom(storedGrinder)
    val state =
        GearFormUiState(
            GearKind.Grinder,
            isNew = false,
            form = form,
            models = Choices.Loaded(persistentListOf(sampleGearModels.first())),
            calibratedAt = storedGrinder.calibratedAt,
        )
    TazzaTheme { GearFormScreen(state, GearTexts(form), GearFormActions()) }
}

@PreviewLightDark
@Composable
private fun NewBrewerNoModelsPreview() {
    val state = GearFormUiState(GearKind.Brewer, models = Choices.Failed(ErrorMessage.Unavailable))
    TazzaTheme { GearFormScreen(state, GearTexts(), GearFormActions()) }
}

package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.ChoicesError
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.sampleModels
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_grinder_title
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.grinder_not_saved
import com.spiderbiggen.tazza.presentation.resources.label_model
import com.spiderbiggen.tazza.presentation.resources.label_nickname
import com.spiderbiggen.tazza.presentation.resources.label_notes
import org.jetbrains.compose.resources.stringResource

/** What the grinder form can ask for. */
internal class AddGrinderActions(
    val onEdit: ((AddGrinderForm) -> AddGrinderForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRetryModels: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The form to add a grinder, connected to its [viewModel]. [onSaved] runs once the grinder is
 * stored, and [onLogin] when the server wants a new login.
 */
@Composable
internal fun AddGrinderScreen(
    viewModel: AddGrinderViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(state.isSaved) { if (state.isSaved) currentOnSaved() }
    AddGrinderScreen(
        state = state,
        texts = viewModel.texts,
        actions =
            AddGrinderActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onRetryModels = viewModel::loadModels,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** The form to add a grinder in the given [state], with [texts] in its text fields. */
@Composable
internal fun AddGrinderScreen(
    state: AddGrinderUiState,
    texts: AddGrinderTexts,
    actions: AddGrinderActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.add_grinder_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            SaveBar(
                SaveStatus(state.canSave, state.isSaving, state.saveError),
                notSaved = stringResource(Res.string.grinder_not_saved),
                onSave = actions.onSave,
                onLogin = actions.onLogin,
            )
        },
    ) { padding ->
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
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
    }
}

@Composable
private fun ModelField(state: AddGrinderUiState, actions: AddGrinderActions) {
    Labelled(stringResource(Res.string.label_model)) {
        when (val models = state.models) {
            Choices.Loading -> Unit
            is Choices.Failed -> ChoicesError(models.message, actions.onRetryModels)
            is Choices.Loaded ->
                Column(Modifier.selectableGroup()) {
                    models.items.forEach { model ->
                        ModelRow(
                            model,
                            isSelected = model.id.value == state.form.modelId,
                            enabled = state.canEdit,
                            onClick = {
                                actions.onEdit { it.copy(modelId = model.id.value) }
                            },
                        )
                    }
                }
        }
    }
}

/** One model with the other names it is sold under. */
@Composable
private fun ModelRow(
    model: GrinderModel,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .selectable(isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(isSelected, onClick = null, enabled = enabled)
        Column(Modifier.padding(start = TazzaTheme.spacing.md)) {
            Text("${model.brand} ${model.name}")
            if (model.aliases.isNotEmpty()) {
                Text(
                    model.aliases.joinToString(", "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AddGrinderPreview() {
    val form = AddGrinderForm(aliasedModel.id.value, nickname = "Kitchen")
    val state = AddGrinderUiState(form, Choices.Loaded(sampleModels))
    TazzaTheme { AddGrinderScreen(state, AddGrinderTexts(form), AddGrinderActions()) }
}

@PreviewLightDark
@Composable
private fun AddGrinderNoModelsPreview() {
    val state = AddGrinderUiState(models = Choices.Failed(ErrorMessage.Unavailable))
    TazzaTheme { AddGrinderScreen(state, AddGrinderTexts(), AddGrinderActions()) }
}

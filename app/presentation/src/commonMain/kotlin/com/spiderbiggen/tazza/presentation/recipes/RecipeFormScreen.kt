package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.presentation.components.DeleteButton
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleBook
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_recipe
import com.spiderbiggen.tazza.presentation.resources.delete_recipe
import com.spiderbiggen.tazza.presentation.resources.delete_recipe_consequence
import com.spiderbiggen.tazza.presentation.resources.delete_recipe_question
import com.spiderbiggen.tazza.presentation.resources.edit_recipe
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.recipe_not_saved
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

/** What the recipe form can ask for. */
internal class RecipeFormActions(
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The recipe form, connected to its [viewModel]. [onDone] runs once it is stored or deleted. */
@Composable
internal fun RecipeFormScreen(
    viewModel: RecipeFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDone = (state as? RecipeFormUiState.Content)?.status == SendStatus.Done
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(isDone) { if (isDone) currentOnDone() }
    RecipeFormScreen(
        state,
        RecipeFormActions(viewModel::save, viewModel::delete, viewModel::load, onLogin, onBack),
    )
}

/** The recipe form in the given [state]. */
@Composable
internal fun RecipeFormScreen(
    state: RecipeFormUiState,
    actions: RecipeFormActions,
    modifier: Modifier = Modifier,
) {
    val content = state as? RecipeFormUiState.Content
    TazzaScreen(
        title = {
            val title =
                if (content?.isNew == true) Res.string.add_recipe else Res.string.edit_recipe
            if (content != null) Text(stringResource(title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            if (content != null) {
                val form = content.form
                val isComplete = form.input.toRecipe("", form.book, Instant.DISTANT_PAST) != null
                SaveBar(
                    SaveStatus(
                        content.canEdit && isComplete,
                        content.status == SendStatus.Sending,
                        (content.status as? SendStatus.Failed)?.message,
                    ),
                    notSaved = stringResource(Res.string.recipe_not_saved),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when (state) {
            RecipeFormUiState.Loading -> LoadingState(Modifier.padding(padding))
            is RecipeFormUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is RecipeFormUiState.Content -> RecipeFields(state, actions, padding)
        }
    }
}

@Composable
private fun RecipeFields(
    state: RecipeFormUiState.Content,
    actions: RecipeFormActions,
    padding: PaddingValues,
) {
    val form = state.form
    val enabled = state.canEdit
    FormColumn(padding) {
        BasicFields(form, enabled)
        PurposeFields(form, enabled)
        StepList(form, enabled)
        RangeList(form, enabled)
        RestAndNotes(form, enabled)
        if (!state.isNew) {
            DeleteButton(
                label = stringResource(Res.string.delete_recipe),
                question = stringResource(Res.string.delete_recipe_question),
                consequence = stringResource(Res.string.delete_recipe_consequence),
                enabled = enabled,
                onDelete = actions.onDelete,
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun RecipeFormPreview() {
    val form = remember { RecipeForm(sampleBook, sampleBook.recipes.last().toInput()) }
    TazzaTheme {
        RecipeFormScreen(RecipeFormUiState.Content(form, isNew = false), RecipeFormActions())
    }
}

package com.spiderbiggen.tazza.presentation.beans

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
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleBeanForm
import com.spiderbiggen.tazza.presentation.preview.sampleFlavorTags
import com.spiderbiggen.tazza.presentation.preview.sampleRoasters
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bean_title
import com.spiderbiggen.tazza.presentation.resources.bean_not_saved
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.label_bean_name
import com.spiderbiggen.tazza.presentation.resources.label_origin
import com.spiderbiggen.tazza.presentation.resources.label_process
import com.spiderbiggen.tazza.presentation.resources.label_tasting_notes
import com.spiderbiggen.tazza.presentation.resources.label_variety
import com.spiderbiggen.tazza.presentation.resources.origin_blend
import com.spiderbiggen.tazza.presentation.resources.taste_tags_hint
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the bean form can ask for. */
internal class AddBeanActions(
    val onEdit: ((AddBeanForm) -> AddBeanForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRetryRoasters: () -> Unit = {},
    val onRetryFlavorTags: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The form to add a bean, connected to its view model. [onSaved] runs once the bean is stored, and
 * [onLogin] when the server wants a new login.
 */
@Composable
internal fun AddBeanScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSaved: (BeanId) -> Unit,
    viewModel: AddBeanViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val savedBean = state.savedBean
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(savedBean) { if (savedBean != null) currentOnSaved(savedBean) }
    AddBeanScreen(
        state = state,
        texts = viewModel.texts,
        actions =
            AddBeanActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onRetryRoasters = viewModel::loadRoasters,
                onRetryFlavorTags = viewModel::loadFlavorTags,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** The form to add a bean in the given [state], with [texts] in its text fields. */
@Composable
internal fun AddBeanScreen(
    state: AddBeanUiState,
    texts: AddBeanTexts,
    actions: AddBeanActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.add_bean_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            SaveBar(
                SaveStatus(state.canSave, state.isSaving, state.saveError),
                notSaved = stringResource(Res.string.bean_not_saved),
                onSave = actions.onSave,
                onLogin = actions.onLogin,
            )
        },
    ) { padding ->
        FormColumn(padding) {
            FactField(texts.name, stringResource(Res.string.label_bean_name), state.canEdit)
            RoasterField(state, texts.roaster, actions)
            FactField(texts.origin, stringResource(Res.string.label_origin), state.canEdit)
            TazzaFilterChip(
                selected = state.form.isBlend,
                onClick = { actions.onEdit { it.copy(isBlend = !it.isBlend) } },
                label = stringResource(Res.string.origin_blend),
                enabled = state.canEdit,
            )
            FactField(texts.process, stringResource(Res.string.label_process), state.canEdit)
            FactField(texts.variety, stringResource(Res.string.label_variety), state.canEdit)
            RoastLevelField(state, actions)
            FlavorTagsField(state, actions)
            TazzaTextField(
                state = texts.flavorNotes,
                label = stringResource(Res.string.label_tasting_notes),
                enabled = state.canEdit,
                placeholder = stringResource(Res.string.taste_tags_hint),
            )
        }
    }
}

@Composable
private fun AddBeanPreview(
    form: AddBeanForm,
    roasters: Choices<Roaster> = Choices.Loaded(sampleRoasters),
    flavorTags: Choices<FlavorTag> = Choices.Loaded(sampleFlavorTags),
    saveError: ErrorMessage? = null,
) {
    val state = AddBeanUiState(form, roasters, flavorTags, saveError = saveError)
    TazzaTheme { AddBeanScreen(state, AddBeanTexts(form), AddBeanActions()) }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AddBeanFilledInPreview() = AddBeanPreview(sampleBeanForm)

@PreviewLightDark
@Composable
private fun AddBeanChooseRoasterPreview() =
    AddBeanPreview(AddBeanForm(name = "Pink Bourbon", roaster = "Ki"))

@PreviewLightDark
@Composable
private fun AddBeanFailuresPreview() =
    AddBeanPreview(
        AddBeanForm(name = "Pink Bourbon"),
        roasters = Choices.Failed(ErrorMessage.Unavailable),
        flavorTags = Choices.Loaded(persistentListOf()),
        saveError = ErrorMessage.LoginExpired,
    )

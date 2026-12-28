package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.DeleteButton
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoActions
import com.spiderbiggen.tazza.presentation.photos.PhotoField
import com.spiderbiggen.tazza.presentation.photos.PhotoPicker
import com.spiderbiggen.tazza.presentation.photos.PhotoSubject
import com.spiderbiggen.tazza.presentation.photos.rememberPhotoPicker
import com.spiderbiggen.tazza.presentation.preview.sampleBeanForm
import com.spiderbiggen.tazza.presentation.preview.sampleFlavorTags
import com.spiderbiggen.tazza.presentation.preview.sampleOrigins
import com.spiderbiggen.tazza.presentation.preview.sampleRoasters
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bean_title
import com.spiderbiggen.tazza.presentation.resources.add_to_catalog_hint
import com.spiderbiggen.tazza.presentation.resources.bean_not_changed
import com.spiderbiggen.tazza.presentation.resources.bean_not_saved
import com.spiderbiggen.tazza.presentation.resources.catalog_delete_consequence
import com.spiderbiggen.tazza.presentation.resources.delete_bean
import com.spiderbiggen.tazza.presentation.resources.delete_named
import com.spiderbiggen.tazza.presentation.resources.edit_bean_title
import com.spiderbiggen.tazza.presentation.resources.label_barcode
import com.spiderbiggen.tazza.presentation.resources.label_bean_name
import com.spiderbiggen.tazza.presentation.resources.label_process
import com.spiderbiggen.tazza.presentation.resources.label_tasting_notes
import com.spiderbiggen.tazza.presentation.resources.label_variety
import com.spiderbiggen.tazza.presentation.resources.origin_blend
import com.spiderbiggen.tazza.presentation.resources.scan_unknown
import com.spiderbiggen.tazza.presentation.resources.taste_tags_hint
import com.spiderbiggen.tazza.presentation.scan.ScanButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource

/** What the bean form can ask for. */
internal class BeanFormActions(
    val onEdit: ((BeanForm) -> BeanForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRetryRoasters: () -> Unit = {},
    val onRetryFlavorTags: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
    val photoPicker: PhotoPicker = PhotoPicker(),
)

/**
 * The form for a bean, connected to its [viewModel]. [onSaved] runs once the bean is stored,
 * [onDeleted] once it is deleted, and [onLogin] when the server wants a new login.
 */
@Composable
internal fun BeanFormScreen(
    viewModel: BeanFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSaved: (BeanId) -> Unit,
    onDeleted: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val savedBean = state.savedBean
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(savedBean) { if (savedBean != null) currentOnSaved(savedBean) }
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) currentOnDeleted() }
    BeanFormScreen(
        state = state,
        texts = viewModel.texts,
        actions =
            BeanFormActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onDelete = viewModel::delete,
                onRetry = viewModel::load,
                onRetryRoasters = viewModel::loadRoasters,
                onRetryFlavorTags = viewModel::loadFlavorTags,
                onLogin = onLogin,
                onBack = onBack,
                photoPicker = rememberPhotoPicker(viewModel.photos::upload),
            ),
    )
}

/** The form for a bean in the given [state], with [texts] in its text fields. */
@Composable
internal fun BeanFormScreen(
    state: BeanFormUiState,
    texts: BeanFormTexts,
    actions: BeanFormActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            val title = if (state.isNew) Res.string.add_bean_title else Res.string.edit_bean_title
            ScreenTitle(title)
        },
        modifier = modifier,
        onBack = actions.onBack,
        bottomBar = {
            if (state.hasForm) {
                SaveBar(
                    SaveStatus(state.canSave, state.isSending, state.sendError),
                    notSaved =
                        stringResource(
                            if (state.isNew) Res.string.bean_not_saved
                            else Res.string.bean_not_changed
                        ),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when {
            state.hasForm ->
                FormColumn(padding) {
                    if (state.isNew) Muted(stringResource(Res.string.add_to_catalog_hint))
                    BeanFields(state, texts, actions)
                    if (!state.isNew) {
                        DeleteButton(
                            label = stringResource(Res.string.delete_bean),
                            question = stringResource(Res.string.delete_named, texts.name.text),
                            consequence = stringResource(Res.string.catalog_delete_consequence),
                            enabled = state.canEdit,
                            onDelete = actions.onDelete,
                        )
                    }
                }
            state.loadError != null ->
                ErrorState(
                    state.loadError,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            else -> LoadingState(Modifier.padding(padding))
        }
    }
}

@Composable
private fun BeanFields(state: BeanFormUiState, texts: BeanFormTexts, actions: BeanFormActions) {
    if (state.isUnknownBarcode) Muted(stringResource(Res.string.scan_unknown))
    PhotoField(
        PhotoSubject.Bag,
        state.form.photo.image,
        state.photo,
        state.canEdit,
        PhotoActions(
            actions.photoPicker,
            onRemove = { actions.onEdit { it.copy(photo = it.photo.with(null)) } },
            onLogin = actions.onLogin,
        ),
    )
    FactField(texts.name, stringResource(Res.string.label_bean_name), state.canEdit)
    RoasterField(state, texts.roaster, actions)
    OriginField(state, texts.origin, actions)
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
    TazzaTextField(
        state = texts.barcode,
        label = stringResource(Res.string.label_barcode),
        enabled = state.canEdit,
        trailingIcon = {
            val onScanned = { code: String -> actions.onEdit { it.copy(barcode = code) } }
            ScanButton(onScanned, enabled = state.canEdit)
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun BeanFormPreview(
    form: BeanForm,
    id: String? = null,
    roasters: Choices<Roaster> = Choices.Loaded(sampleRoasters),
    flavorTags: Choices<FlavorTag> = Choices.Loaded(sampleFlavorTags),
    origins: ImmutableList<Origin> = persistentListOf(),
    saveError: ErrorMessage? = null,
) {
    val state =
        MapBeanFormUiState()(
            BeanFormKey(id?.let(::BeanId)),
            form,
            BeanFormOptions(roasters, flavorTags, origins),
            FormProgress(status = saveError?.let(SendStatus::Failed) ?: SendStatus.Idle),
        )
    TazzaTheme { BeanFormScreen(state, BeanFormTexts(form), BeanFormActions()) }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BeanFormFilledInPreview() = BeanFormPreview(sampleBeanForm)

@PreviewLightDark
@Composable
private fun BeanFormChooseRoasterPreview() =
    BeanFormPreview(BeanForm(name = "Pink Bourbon", roaster = "Ki"))

@PreviewLightDark
@Composable
private fun BeanFormOriginPreview() =
    BeanFormPreview(
        BeanForm(origin = "yirga"),
        roasters = Choices.Loading,
        flavorTags = Choices.Loading,
        origins = sampleOrigins,
    )

@PreviewLightDark
@Composable
private fun BeanFormFailuresPreview() =
    BeanFormPreview(
        BeanForm(name = "Pink Bourbon"),
        roasters = Choices.Failed(ErrorMessage.Unavailable),
        flavorTags = Choices.Loaded(persistentListOf()),
        saveError = ErrorMessage.LoginExpired,
    )

@PreviewLightDark
@Composable
private fun BeanFormEditPreview() =
    BeanFormPreview(
        sampleBeanForm.copy(isStarted = true),
        id = "bean",
        roasters = Choices.Loading,
        flavorTags = Choices.Loading,
    )

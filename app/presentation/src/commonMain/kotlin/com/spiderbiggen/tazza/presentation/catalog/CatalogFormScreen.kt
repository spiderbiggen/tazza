package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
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
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoActions
import com.spiderbiggen.tazza.presentation.photos.PhotoField
import com.spiderbiggen.tazza.presentation.photos.PhotoPicker
import com.spiderbiggen.tazza.presentation.photos.PhotoSubject
import com.spiderbiggen.tazza.presentation.photos.rememberPhotoPicker
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_brewer_title
import com.spiderbiggen.tazza.presentation.resources.add_grinder_title
import com.spiderbiggen.tazza.presentation.resources.add_roaster_title
import com.spiderbiggen.tazza.presentation.resources.add_to_catalog_hint
import com.spiderbiggen.tazza.presentation.resources.catalog_delete_consequence
import com.spiderbiggen.tazza.presentation.resources.catalog_not_changed
import com.spiderbiggen.tazza.presentation.resources.catalog_not_saved
import com.spiderbiggen.tazza.presentation.resources.delete_brewer
import com.spiderbiggen.tazza.presentation.resources.delete_grinder
import com.spiderbiggen.tazza.presentation.resources.delete_named
import com.spiderbiggen.tazza.presentation.resources.delete_roaster
import com.spiderbiggen.tazza.presentation.resources.edit_brewer_title
import com.spiderbiggen.tazza.presentation.resources.edit_grinder_title
import com.spiderbiggen.tazza.presentation.resources.edit_roaster_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the catalog form can ask for. */
internal class CatalogFormActions(
    val onEdit: ((CatalogForm) -> CatalogForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
    val photoPicker: PhotoPicker = PhotoPicker(),
)

/**
 * The form for a shared row, connected to its [viewModel]. [onDone] runs once it is stored or
 * deleted, and [onLogin] when the server wants a new login.
 */
@Composable
internal fun CatalogFormScreen(
    viewModel: CatalogFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(state.isDone) { if (state.isDone) currentOnDone() }
    CatalogFormScreen(
        state,
        viewModel.texts,
        CatalogFormActions(
            viewModel::edit,
            viewModel::save,
            viewModel::delete,
            viewModel::load,
            onLogin,
            onBack,
            rememberPhotoPicker(viewModel.photos::upload),
        ),
    )
}

/** The form for a shared row in the given [state], with [texts] in its text fields. */
@Composable
internal fun CatalogFormScreen(
    state: CatalogFormUiState,
    texts: CatalogTexts,
    actions: CatalogFormActions,
    modifier: Modifier = Modifier,
) {
    val notSaved = if (state.isNew) Res.string.catalog_not_saved else Res.string.catalog_not_changed
    TazzaScreen(
        title = { ScreenTitle(state.title()) },
        modifier = modifier,
        onBack = actions.onBack,
        bottomBar = {
            if (state.hasForm) {
                SaveBar(
                    SaveStatus(state.canSave, state.isSending, state.sendError),
                    stringResource(notSaved),
                    actions.onSave,
                    actions.onLogin,
                )
            }
        },
    ) { padding ->
        when {
            state.hasForm ->
                FormColumn(padding) {
                    if (state.isNew) Muted(stringResource(Res.string.add_to_catalog_hint))
                    if (state.kind == CatalogKind.Roaster) LogoField(state, actions)
                    CatalogFields(state, texts, actions.onEdit)
                    if (!state.isNew) DeleteRow(state, texts, actions.onDelete)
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
private fun LogoField(state: CatalogFormUiState, actions: CatalogFormActions) {
    PhotoField(
        PhotoSubject.Logo,
        state.form.photo.image,
        state.photo,
        state.canEdit,
        PhotoActions(
            actions.photoPicker,
            onRemove = { actions.onEdit { it.copy(photo = it.photo.with(null)) } },
            onLogin = actions.onLogin,
        ),
    )
}

@Composable
private fun DeleteRow(state: CatalogFormUiState, texts: CatalogTexts, onDelete: () -> Unit) {
    val label =
        when (state.kind) {
            CatalogKind.Roaster -> Res.string.delete_roaster
            CatalogKind.Grinder -> Res.string.delete_grinder
            CatalogKind.Brewer -> Res.string.delete_brewer
        }
    DeleteButton(
        label = stringResource(label),
        question = stringResource(Res.string.delete_named, texts[CatalogField.Name].text),
        consequence = stringResource(Res.string.catalog_delete_consequence),
        enabled = state.canEdit,
        onDelete = onDelete,
    )
}

private fun CatalogFormUiState.title(): StringResource =
    when (kind) {
        CatalogKind.Roaster ->
            if (isNew) Res.string.add_roaster_title else Res.string.edit_roaster_title
        CatalogKind.Grinder ->
            if (isNew) Res.string.add_grinder_title else Res.string.edit_grinder_title
        CatalogKind.Brewer ->
            if (isNew) Res.string.add_brewer_title else Res.string.edit_brewer_title
    }

@Composable
private fun CatalogFormPreview(
    kind: CatalogKind,
    form: CatalogForm,
    isNew: Boolean = true,
    status: SendStatus = SendStatus.Idle,
) {
    val key = CatalogFormKey(kind, "id", isNew)
    val state = MapCatalogFormUiState()(key, form, FormProgress(status = status))
    TazzaTheme { CatalogFormScreen(state, CatalogTexts(state.form), CatalogFormActions()) }
}

@PreviewLightDark
@Composable
private fun NewRoasterPreview() {
    val form = CatalogForm(mapOf(CatalogField.Name to "Nordlys"))
    CatalogFormPreview(CatalogKind.Roaster, form)
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun NewGrinderModelPreview() {
    val form =
        CatalogForm(
            mapOf(CatalogField.Brand to "Two", CatalogField.MainMin to "0"),
            scale = GrinderScale.CoarseFine,
        )
    CatalogFormPreview(CatalogKind.Grinder, form)
}

@PreviewLightDark
@Composable
private fun EditBrewerModelPreview() {
    val form =
        CatalogForm(
            mapOf(CatalogField.Brand to "Hario", CatalogField.Name to "V60 02"),
            category = MethodCategory.Filter,
            tempControl = TempControl.Adjustable,
            isStarted = true,
        )
    CatalogFormPreview(
        CatalogKind.Brewer,
        form,
        isNew = false,
        status = SendStatus.Failed(ErrorMessage.UsedByOthers),
    )
}

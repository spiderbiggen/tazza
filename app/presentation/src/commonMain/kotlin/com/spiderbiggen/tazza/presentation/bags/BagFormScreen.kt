package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.beans.originText
import com.spiderbiggen.tazza.presentation.components.DeleteButton
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.photos.BeanPicture
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bag
import com.spiderbiggen.tazza.presentation.resources.bag_delete_consequence
import com.spiderbiggen.tazza.presentation.resources.bag_delete_question
import com.spiderbiggen.tazza.presentation.resources.bag_not_changed
import com.spiderbiggen.tazza.presentation.resources.bag_not_saved
import com.spiderbiggen.tazza.presentation.resources.delete_bag
import com.spiderbiggen.tazza.presentation.resources.edit_bag_title
import org.jetbrains.compose.resources.stringResource

/** What the bag form can ask for. */
internal class BagFormActions(
    val onEdit: ((BagForm) -> BagForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The form for a bag, connected to its [viewModel]. [onSaved] runs once it is stored, and
 * [onDeleted] once it is deleted.
 */
@Composable
internal fun BagFormScreen(
    viewModel: BagFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val content = state as? BagFormUiState.Content
    val isDone = content?.isDone == true
    val currentOnDone by
        rememberUpdatedState(if (content?.isDeleted == true) onDeleted else onSaved)
    LaunchedEffect(isDone) { if (isDone) currentOnDone() }
    BagFormScreen(
        state = state,
        texts = viewModel.texts,
        actions =
            BagFormActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onDelete = viewModel::delete,
                onRetry = viewModel::load,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** The form for a bag in the given [state], with [texts] as what is typed. */
@Composable
internal fun BagFormScreen(
    state: BagFormUiState,
    texts: BagFormTexts,
    actions: BagFormActions,
    modifier: Modifier = Modifier,
) {
    val content = state as? BagFormUiState.Content
    val title = if (content?.stored == null) Res.string.add_bag else Res.string.edit_bag_title
    TazzaScreen(
        title = {
            if (content != null) ScreenTitle(title)
        },
        modifier = modifier,
        onBack = actions.onBack,
        bottomBar = {
            if (content != null) {
                SaveBar(
                    SaveStatus(content.canSave, content.isSaving, content.saveError),
                    notSaved =
                        stringResource(
                            if (content.stored == null) Res.string.bag_not_saved
                            else Res.string.bag_not_changed
                        ),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when (state) {
            BagFormUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BagFormUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is BagFormUiState.Content ->
                FormColumn(padding) {
                    BeanCard(state.bean)
                    RoastDateField(state.form, state.today, state.canEdit, actions.onEdit)
                    SizeField(state.form, texts.otherSize, state.canEdit, actions.onEdit)
                    PurchaseFields(state, texts, actions.onEdit)
                    if (state.stored != null) {
                        DeleteButton(
                            label = stringResource(Res.string.delete_bag),
                            question = stringResource(Res.string.bag_delete_question),
                            consequence = stringResource(Res.string.bag_delete_consequence),
                            enabled = state.canEdit,
                            onDelete = actions.onDelete,
                        )
                    }
                }
        }
    }
}

/** The bean the bag is of. */
@Composable
private fun BeanCard(detail: BeanDetail) {
    val bean = detail.bean
    TazzaCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(TazzaTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        ) {
            BeanPicture(bean)
            Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
                RowTitle(bean.name)
                val source = listOfNotNull(detail.roasterName, bean.originText())
                if (source.isNotEmpty()) Muted(source.joinToString(" \u00B7 "))
                BeanRoast(bean)
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BagFormPreview() {
    val form =
        BagForm("id", sampleToday, isOtherSize = true, otherSize = "227", openedOn = sampleToday)
    val state =
        BagFormUiState.Content(completeDetail, null, sampleToday, form, canSave = form.canSave)
    TazzaTheme { BagFormScreen(state, BagFormTexts().apply { show(form) }, BagFormActions()) }
}

@PreviewLightDark
@Composable
private fun BagFormFailedPreview() {
    val state =
        BagFormUiState.Content(
            completeDetail,
            null,
            sampleToday,
            BagForm("id", size = BAG_SIZES.first()),
            canSave = true,
            saveError = ErrorMessage.LoginExpired,
        )
    TazzaTheme { BagFormScreen(state, BagFormTexts(), BagFormActions()) }
}

package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.spiderbiggen.tazza.design.components.BeanThumb
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.beans.originText
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_bag
import com.spiderbiggen.tazza.presentation.resources.bag_not_saved
import com.spiderbiggen.tazza.presentation.resources.edit_bag_title
import com.spiderbiggen.tazza.presentation.resources.go_back
import org.jetbrains.compose.resources.stringResource

/** What the bag form can ask for. */
internal class BagFormActions(
    val onEdit: ((BagForm) -> BagForm) -> Unit = {},
    val onSave: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The form for a bag, connected to its [viewModel]. */
@Composable
internal fun BagFormScreen(
    viewModel: BagFormViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isSaved = (state as? BagFormUiState.Content)?.isSaved == true
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(isSaved) { if (isSaved) currentOnSaved() }
    BagFormScreen(
        state = state,
        otherSize = viewModel.otherSize,
        actions =
            BagFormActions(
                onEdit = viewModel::edit,
                onSave = viewModel::save,
                onRetry = viewModel::load,
                onLogin = onLogin,
                onBack = onBack,
            ),
    )
}

/** The form for a bag in the given [state], with [otherSize] as the size that is typed. */
@Composable
internal fun BagFormScreen(
    state: BagFormUiState,
    otherSize: TextFieldState,
    actions: BagFormActions,
    modifier: Modifier = Modifier,
) {
    val content = state as? BagFormUiState.Content
    val title = if (content?.stored == null) Res.string.add_bag else Res.string.edit_bag_title
    TazzaScreen(
        title = {
            if (content != null) Text(stringResource(title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            if (content != null) {
                SaveBar(
                    SaveStatus(content.canSave, content.isSaving, content.saveError),
                    notSaved = stringResource(Res.string.bag_not_saved),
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
                    SizeField(state.form, otherSize, state.canEdit, actions.onEdit)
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
            BeanThumb(bean.roastLevel?.toRoastShade())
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
    val form = BagForm("id", sampleToday, isOtherSize = true, otherSize = "227")
    val state = BagFormUiState.Content(completeDetail, null, sampleToday, form)
    TazzaTheme { BagFormScreen(state, TextFieldState("227"), BagFormActions()) }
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
            saveError = ErrorMessage.LoginExpired,
        )
    TazzaTheme { BagFormScreen(state, TextFieldState(), BagFormActions()) }
}

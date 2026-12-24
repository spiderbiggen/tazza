package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.usecases.grindSettings
import com.spiderbiggen.tazza.presentation.brews.Dial
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.SaveBar
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.grind_settings
import com.spiderbiggen.tazza.presentation.resources.grind_settings_hint
import com.spiderbiggen.tazza.presentation.resources.label_coarse
import com.spiderbiggen.tazza.presentation.resources.label_fine
import com.spiderbiggen.tazza.presentation.resources.label_grind
import com.spiderbiggen.tazza.presentation.resources.settings_not_saved
import com.spiderbiggen.tazza.presentation.resources.usual_none
import com.spiderbiggen.tazza.presentation.resources.usual_range
import com.spiderbiggen.tazza.presentation.resources.usual_remove
import com.spiderbiggen.tazza.presentation.resources.usual_remove_for
import com.spiderbiggen.tazza.presentation.resources.usual_set
import com.spiderbiggen.tazza.presentation.resources.usual_set_for
import org.jetbrains.compose.resources.stringResource

/** What the screen with the grind settings can ask for. */
internal class GrindSettingsActions(
    val onSave: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The usual settings of a grinder, connected to their [viewModel]. [onDone] runs once stored. */
@Composable
internal fun GrindSettingsScreen(
    viewModel: GrindSettingsViewModel,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDone = (state as? GrindSettingsUiState.Content)?.isDone == true
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(isDone) { if (isDone) currentOnDone() }
    GrindSettingsScreen(
        state,
        GrindSettingsActions(viewModel::save, viewModel::load, onLogin, onBack),
    )
}

/** The usual settings of a grinder in the given [state]. */
@Composable
internal fun GrindSettingsScreen(
    state: GrindSettingsUiState,
    actions: GrindSettingsActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.grind_settings), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = {
            if (state is GrindSettingsUiState.Content) {
                SaveBar(
                    SaveStatus(
                        state.canEdit && state.form.isValid,
                        state.isSending,
                        state.sendError,
                    ),
                    notSaved = stringResource(Res.string.settings_not_saved),
                    onSave = actions.onSave,
                    onLogin = actions.onLogin,
                )
            }
        },
    ) { padding ->
        when (state) {
            GrindSettingsUiState.Loading -> LoadingState(Modifier.padding(padding))
            is GrindSettingsUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is GrindSettingsUiState.Content -> SettingsList(state, padding)
        }
    }
}

@Composable
private fun SettingsList(state: GrindSettingsUiState.Content, padding: PaddingValues) {
    val own = state.form.settings.own
    FormColumn(padding) {
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
            Text(own.name, style = MaterialTheme.typography.titleLarge)
            Muted(stringResource(Res.string.grind_settings_hint))
        }
        state.form.fields.forEach {
            UsualGrindCard(it, own.model, state.form.settings.beans, state.canEdit)
        }
    }
}

@Composable
private fun UsualGrindCard(
    field: UsualGrindField,
    model: GrinderModel,
    beans: List<Bean>,
    enabled: Boolean,
) {
    val method = field.grind.method.name
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        method,
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    field.grind.range?.let {
                        val (min, max) = formatNumber(it.start) to formatNumber(it.endInclusive)
                        Muted(stringResource(Res.string.usual_range, min, max))
                    }
                    if (!field.isSet) Muted(stringResource(Res.string.usual_none))
                }
                SetButton(field, method, enabled)
            }
            if (field.isSet) {
                Dials(field, model, enabled)
                if (beans.isNotEmpty()) BeanOffsets(field, beans, enabled)
            }
        }
    }
}

@Composable
private fun SetButton(field: UsualGrindField, method: String, enabled: Boolean) {
    val (label, description) =
        if (field.isSet) Res.string.usual_remove to Res.string.usual_remove_for
        else Res.string.usual_set to Res.string.usual_set_for
    val spoken = stringResource(description, method)
    TextButton(
        onClick = { if (field.isSet) field.remove() else field.set() },
        Modifier.semantics { contentDescription = spoken },
        enabled = enabled,
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun Dials(field: UsualGrindField, model: GrinderModel, enabled: Boolean) {
    val fine = model.fine
    val label =
        stringResource(if (fine == null) Res.string.label_grind else Res.string.label_coarse)
    val method = field.grind.method.name
    Dial(label, field.main, model.main, enabled, field.main::show, "$method, $label")
    if (fine != null) {
        val fineLabel = stringResource(Res.string.label_fine)
        Dial(fineLabel, field.fine, fine, enabled, field.fine::show, "$method, $fineLabel")
    }
}

@PreviewLightDark
@Composable
private fun GrindSettingsPreview() {
    val form = remember {
        val grinder = sampleHome.gear.grinders.first().grinder
        sampleHome.grindSettings(grinder.id)?.let { GrindSettingsForm(it) }
    }
    form?.fields?.last { it.grind.range != null }?.set()
    TazzaTheme {
        form?.let { GrindSettingsScreen(GrindSettingsUiState.Content(it), GrindSettingsActions()) }
    }
}

package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.presentation.brews.toDateText
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.ChoicesError
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.burrs_calibrated
import com.spiderbiggen.tazza.presentation.resources.burrs_hint
import com.spiderbiggen.tazza.presentation.resources.burrs_moved
import com.spiderbiggen.tazza.presentation.resources.gear_not_listed
import com.spiderbiggen.tazza.presentation.resources.label_burrs
import com.spiderbiggen.tazza.presentation.resources.label_model
import org.jetbrains.compose.resources.stringResource

/** The choice of model for new gear. Existing gear shows the model it has. */
@Composable
internal fun ModelField(state: GearFormUiState, actions: GearFormActions) {
    Labelled(stringResource(Res.string.label_model)) {
        when (val models = state.models) {
            Choices.Loading -> Unit
            is Choices.Failed -> ChoicesError(models.message, actions.onRetry)
            is Choices.Loaded ->
                if (state.isNew) {
                    Column(Modifier.selectableGroup()) {
                        models.items.forEach { model ->
                            ModelRow(
                                model,
                                isSelected = model.id == state.form.modelId,
                                enabled = state.canEdit,
                                onClick = { actions.onEdit { it.copy(modelId = model.id) } },
                            )
                        }
                        TextButton(actions.onAddModel, enabled = state.canEdit) {
                            Text(stringResource(Res.string.gear_not_listed))
                        }
                    }
                } else {
                    models.items.forEach { Text(it.name) }
                }
        }
    }
}

/** One model with the other names it is sold under. */
@Composable
private fun ModelRow(
    model: GearModel,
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
            Text(model.name)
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

/** Records that the burrs of a grinder were moved, after which older settings no longer count. */
@Composable
internal fun BurrsField(state: GearFormUiState, actions: GearFormActions) {
    Labelled(stringResource(Res.string.label_burrs)) {
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
            state.calibratedAt?.let {
                Muted(stringResource(Res.string.burrs_calibrated, it.toDateText()))
            }
            TazzaFilterChip(
                selected = state.form.hasMovedBurrs,
                onClick = { actions.onEdit { it.copy(hasMovedBurrs = !it.hasMovedBurrs) } },
                label = stringResource(Res.string.burrs_moved),
                enabled = state.canEdit,
            )
            Muted(stringResource(Res.string.burrs_hint))
        }
    }
}

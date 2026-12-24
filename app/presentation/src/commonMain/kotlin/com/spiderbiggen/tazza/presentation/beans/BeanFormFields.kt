package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.ChoicesError
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.label_flavour
import com.spiderbiggen.tazza.presentation.resources.label_origin
import com.spiderbiggen.tazza.presentation.resources.label_roast
import com.spiderbiggen.tazza.presentation.resources.label_roaster
import com.spiderbiggen.tazza.presentation.resources.roaster_add
import com.spiderbiggen.tazza.presentation.resources.roaster_choose
import com.spiderbiggen.tazza.presentation.resources.roaster_new
import org.jetbrains.compose.resources.stringResource

/** A field for a short text that is usually a name. */
@Composable
internal fun FactField(state: TextFieldState, label: String, enabled: Boolean) {
    TazzaTextField(
        state = state,
        label = label,
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
    )
}

/** The roaster's name, with the roasters that match it or the offer to add it. */
@Composable
internal fun RoasterField(state: BeanFormUiState, text: TextFieldState, actions: BeanFormActions) {
    val form = state.form
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
        FactField(text, stringResource(Res.string.label_roaster), state.canEdit)
        if (form.needsRoasterChoice) Hint(stringResource(Res.string.roaster_choose))
        if (form.chosenRoaster?.id == null && form.chosenRoaster != null) {
            Hint(stringResource(Res.string.roaster_new))
        }
        when (val roasters = state.roasters) {
            Choices.Loading -> Unit
            is Choices.Failed -> ChoicesError(roasters.message, actions.onRetryRoasters)
            is Choices.Loaded ->
                RoasterOptions(form.roasterSuggestions(roasters.items), form, state.canEdit) {
                    choice ->
                    actions.onEdit { it.withRoaster(choice) }
                }
        }
    }
}

@Composable
private fun RoasterOptions(
    suggestions: RoasterSuggestions,
    form: BeanForm,
    enabled: Boolean,
    onChoose: (RoasterChoice) -> Unit,
) {
    Suggestions(suggestions.existing, { it.name }, enabled) {
        onChoose(RoasterChoice(it.name, it.id.value))
    }
    if (suggestions.canAdd) {
        val name = form.roaster.trim()
        TextButton({ onChoose(RoasterChoice(name, id = null)) }, enabled = enabled) {
            Text(stringResource(Res.string.roaster_add, name))
        }
    }
}

/** The origin, with the countries and regions that match it. */
@Composable
internal fun OriginField(state: BeanFormUiState, text: TextFieldState, actions: BeanFormActions) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
        FactField(text, stringResource(Res.string.label_origin), state.canEdit)
        val origins = state.form.originSuggestions(state.origins)
        Suggestions(origins, { it.fullName }, state.canEdit) { origin ->
            actions.onEdit { it.copy(origin = origin.country) }
        }
    }
}

/** What the typed text may mean, to choose from. */
@Composable
private fun <T> Suggestions(
    items: List<T>,
    label: (T) -> String,
    enabled: Boolean,
    onChoose: (T) -> Unit,
) {
    if (items.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        items.forEach { item ->
            TazzaFilterChip(
                selected = false,
                onClick = { onChoose(item) },
                label = label(item),
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** The roast levels, of which one can be chosen. */
@Composable
internal fun RoastLevelField(state: BeanFormUiState, actions: BeanFormActions) {
    Labelled(stringResource(Res.string.label_roast)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            RoastLevel.entries.forEach { level ->
                TazzaFilterChip(
                    selected = state.form.roastLevel == level,
                    // Tapping the chosen level again takes it back, since it is optional.
                    onClick = {
                        actions.onEdit {
                            it.copy(roastLevel = level.takeIf { _ -> it.roastLevel != level })
                        }
                    },
                    label = level.label(),
                    enabled = state.canEdit,
                )
            }
        }
    }
}

/** The flavour tags, of which any number can be chosen. */
@Composable
internal fun FlavorTagsField(state: BeanFormUiState, actions: BeanFormActions) {
    Labelled(stringResource(Res.string.label_flavour)) {
        when (val tags = state.flavorTags) {
            Choices.Loading -> Unit
            is Choices.Failed -> ChoicesError(tags.message, actions.onRetryFlavorTags)
            is Choices.Loaded ->
                FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
                    tags.items.forEach { tag ->
                        TazzaFilterChip(
                            selected = tag.id.value in state.form.flavorTags,
                            onClick = { actions.onEdit { it.toggleTag(tag.id) } },
                            label = tag.name,
                            enabled = state.canEdit,
                        )
                    }
                }
        }
    }
}

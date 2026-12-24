package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.gear.label
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.aliases_hint
import com.spiderbiggen.tazza.presentation.resources.dial_max
import com.spiderbiggen.tazza.presentation.resources.dial_min
import com.spiderbiggen.tazza.presentation.resources.dial_step
import com.spiderbiggen.tazza.presentation.resources.dial_step_hint
import com.spiderbiggen.tazza.presentation.resources.finer_higher
import com.spiderbiggen.tazza.presentation.resources.finer_lower
import com.spiderbiggen.tazza.presentation.resources.label_aliases
import com.spiderbiggen.tazza.presentation.resources.label_brand
import com.spiderbiggen.tazza.presentation.resources.label_coarse
import com.spiderbiggen.tazza.presentation.resources.label_country
import com.spiderbiggen.tazza.presentation.resources.label_fine
import com.spiderbiggen.tazza.presentation.resources.label_finer
import com.spiderbiggen.tazza.presentation.resources.label_model
import com.spiderbiggen.tazza.presentation.resources.label_name
import com.spiderbiggen.tazza.presentation.resources.label_notes
import com.spiderbiggen.tazza.presentation.resources.label_scale
import com.spiderbiggen.tazza.presentation.resources.label_settings
import com.spiderbiggen.tazza.presentation.resources.label_temp_control
import com.spiderbiggen.tazza.presentation.resources.label_type
import com.spiderbiggen.tazza.presentation.resources.label_website
import com.spiderbiggen.tazza.presentation.resources.scale_clicks
import com.spiderbiggen.tazza.presentation.resources.scale_coarse_fine
import com.spiderbiggen.tazza.presentation.resources.scale_single
import com.spiderbiggen.tazza.presentation.resources.temp_control_adjustable
import com.spiderbiggen.tazza.presentation.resources.temp_control_fixed
import com.spiderbiggen.tazza.presentation.resources.temp_control_hint
import com.spiderbiggen.tazza.presentation.resources.temp_control_none
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private typealias OnEdit = ((CatalogForm) -> CatalogForm) -> Unit

/** The fields for the kind of row in [state]. */
@Composable
internal fun CatalogFields(state: CatalogFormUiState, texts: CatalogTexts, onEdit: OnEdit) {
    when (state.kind) {
        CatalogKind.Roaster -> {
            Field(texts, CatalogField.Name, Res.string.label_name, state.canEdit)
            Field(texts, CatalogField.Country, Res.string.label_country, state.canEdit)
            Field(texts, CatalogField.Website, Res.string.label_website, state.canEdit)
        }
        CatalogKind.Grinder -> {
            ModelFields(texts, state.canEdit)
            GrinderFields(state, texts, onEdit)
        }
        CatalogKind.Brewer -> {
            ModelFields(texts, state.canEdit)
            BrewerFields(state, onEdit)
            TazzaTextField(
                texts[CatalogField.Notes],
                stringResource(Res.string.label_notes),
                enabled = state.canEdit,
                singleLine = false,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
    }
}

@Composable
private fun ModelFields(texts: CatalogTexts, enabled: Boolean) {
    Field(texts, CatalogField.Brand, Res.string.label_brand, enabled)
    Field(texts, CatalogField.Name, Res.string.label_model, enabled)
    TazzaTextField(
        texts[CatalogField.Aliases],
        stringResource(Res.string.label_aliases),
        enabled = enabled,
        placeholder = stringResource(Res.string.aliases_hint),
        keyboardOptions = keyboardOf(CatalogField.Aliases),
    )
}

@Composable
private fun GrinderFields(state: CatalogFormUiState, texts: CatalogTexts, onEdit: OnEdit) {
    val form = state.form
    Labelled(stringResource(Res.string.label_scale)) {
        OneOf(GrinderScale.entries, form.scale, { it.label() }, state.canEdit) { scale ->
            onEdit { it.copy(scale = scale) }
        }
    }
    Labelled(stringResource(Res.string.label_finer)) {
        OneOf(FinerIs.entries, form.finerIs, { it.label() }, state.canEdit) { finer ->
            onEdit { it.copy(finerIs = finer) }
        }
    }
    val hasTwoDials = form.scale == GrinderScale.CoarseFine
    DialFields(
        if (hasTwoDials) Res.string.label_coarse else Res.string.label_settings,
        listOf(CatalogField.MainMin, CatalogField.MainMax, CatalogField.MainStep),
        texts,
        state.canEdit,
    )
    if (hasTwoDials) {
        DialFields(
            Res.string.label_fine,
            listOf(CatalogField.FineMin, CatalogField.FineMax, CatalogField.FineStep),
            texts,
            state.canEdit,
        )
    }
    Muted(stringResource(Res.string.dial_step_hint))
}

/** The lowest setting, highest setting and step of a dial, in that order in [fields]. */
@Composable
private fun DialFields(
    label: StringResource,
    fields: List<CatalogField>,
    texts: CatalogTexts,
    enabled: Boolean,
) {
    val labels = listOf(Res.string.dial_min, Res.string.dial_max, Res.string.dial_step)
    Labelled(stringResource(label)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            fields.zip(labels) { field, name ->
                Field(texts, field, name, enabled, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BrewerFields(state: CatalogFormUiState, onEdit: OnEdit) {
    Labelled(stringResource(Res.string.label_type)) {
        OneOf(MethodCategory.entries, state.form.category, { it.label() }, state.canEdit) { type ->
            onEdit { it.copy(category = type) }
        }
    }
    Labelled(stringResource(Res.string.label_temp_control)) {
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
            OneOf(
                TempControl.entries,
                state.form.tempControl,
                { it.controlLabel() },
                state.canEdit,
            ) { control ->
                onEdit { it.copy(tempControl = control) }
            }
            Muted(stringResource(Res.string.temp_control_hint))
        }
    }
}

@Composable
private fun <T> OneOf(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    enabled: Boolean,
    onChoose: (T) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        options.forEach { option ->
            TazzaFilterChip(
                selected = option == selected,
                onClick = { onChoose(option) },
                label = label(option),
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun Field(
    texts: CatalogTexts,
    field: CatalogField,
    label: StringResource,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    TazzaTextField(
        texts[field],
        stringResource(label),
        modifier,
        enabled = enabled,
        keyboardOptions = keyboardOf(field),
    )
}

private fun keyboardOf(field: CatalogField): KeyboardOptions =
    when (field) {
        CatalogField.Website ->
            KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next)
        CatalogField.MainMin,
        CatalogField.MainMax,
        CatalogField.MainStep,
        CatalogField.FineMin,
        CatalogField.FineMax,
        CatalogField.FineStep ->
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
        else ->
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            )
    }

@Composable
private fun GrinderScale.label(): String =
    stringResource(
        when (this) {
            GrinderScale.Single -> Res.string.scale_single
            GrinderScale.Clicks -> Res.string.scale_clicks
            GrinderScale.CoarseFine -> Res.string.scale_coarse_fine
        }
    )

@Composable
private fun FinerIs.label(): String =
    stringResource(
        when (this) {
            FinerIs.Lower -> Res.string.finer_lower
            FinerIs.Higher -> Res.string.finer_higher
        }
    )

@Composable
private fun TempControl.controlLabel(): String =
    stringResource(
        when (this) {
            TempControl.None -> Res.string.temp_control_none
            TempControl.Fixed -> Res.string.temp_control_fixed
            TempControl.Adjustable -> Res.string.temp_control_adjustable
        }
    )

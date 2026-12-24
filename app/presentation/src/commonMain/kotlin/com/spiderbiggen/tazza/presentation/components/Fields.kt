package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.presentation.brews.isOptionalAmount
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Two fields next to each other. */
@Composable
internal fun Halves(
    alignment: Alignment.Vertical = Alignment.Top,
    content: @Composable (Modifier) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = alignment,
    ) {
        content(Modifier.weight(1f))
    }
}

/** A field for a number. Without [isValid] it is for an amount. */
@Composable
internal fun NumberField(
    state: TextFieldState,
    label: StringResource,
    unit: String?,
    enabled: Boolean,
    modifier: Modifier,
    isValid: Boolean = isOptionalAmount(state.text.toString()),
) {
    TazzaTextField(
        state,
        stringResource(label),
        modifier,
        suffix = unit,
        isError = !isValid,
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

/** A field for words. */
@Composable
internal fun WordsField(
    state: TextFieldState,
    label: StringResource,
    enabled: Boolean,
    hint: String? = null,
    isSingleLine: Boolean = true,
) {
    TazzaTextField(
        state,
        stringResource(label),
        placeholder = hint,
        singleLine = isSingleLine,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

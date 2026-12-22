package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/**
 * Outlined text field: 12 dp corners, label on the border, crema border and caret on focus.
 * [suffix] is a fixed text after the value, such as a unit.
 */
@Composable
fun TazzaTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    suffix: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        trailingIcon = trailingIcon,
        suffix = suffix?.let { { Text(it) } },
        isError = isError,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        lineLimits =
            if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
        shape = MaterialTheme.shapes.medium,
        colors = fieldColors(),
    )
}

/**
 * A [TazzaTextField] for a password: the text is hidden and cannot be copied. The device's setting
 * decides whether the last character shows for a moment. [onDone] runs when the user confirms with
 * the keyboard.
 */
@Composable
fun TazzaPasswordField(
    state: TextFieldState,
    label: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    OutlinedSecureTextField(
        state = state,
        modifier = modifier,
        label = { Text(label) },
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        onKeyboardAction = { onDone() },
        shape = MaterialTheme.shapes.medium,
        colors = fieldColors(),
    )
}

@Composable
private fun fieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        cursorColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    )

@PreviewLightDark
@PreviewFontScale
@Composable
private fun TazzaTextFieldPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TazzaTextField(
                TextFieldState(),
                label = "Notes",
                placeholder = "Aroma, water, anything odd",
            )
            TazzaTextField(TextFieldState("Dry and floral"), label = "Notes")
            TazzaTextField(TextFieldState("18"), label = "Dose", suffix = "g")
            TazzaTextField(TextFieldState("x"), label = "Dose", isError = true)
            TazzaPasswordField(TextFieldState("secret"), label = "Password", onDone = {})
        }
    }
}

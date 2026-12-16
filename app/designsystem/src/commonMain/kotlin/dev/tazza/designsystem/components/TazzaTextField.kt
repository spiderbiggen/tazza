package dev.tazza.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tazza.designsystem.preview.ThemePreviews
import org.jetbrains.compose.ui.tooling.preview.Preview

/** Outlined text field: 12 dp corners, label on the border, crema border and caret on focus. */
@Composable
fun TazzaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

@Preview
@Composable
private fun TazzaTextFieldPreview() {
    ThemePreviews {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TazzaTextField(value = "", onValueChange = {}, label = "Notes", placeholder = "Aroma, water, anything odd")
            TazzaTextField(value = "Dry and floral", onValueChange = {}, label = "Notes")
        }
    }
}

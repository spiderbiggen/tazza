package dev.tazza.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.tazza.designsystem.TazzaTheme
import dev.tazza.designsystem.preview.PreviewSurface

/** Choice chip. Selected: solid [accent] with a check mark. Unselected: tonal, no border. */
@Composable
fun TazzaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    onAccent: Color = TazzaTheme.extra.onAccent,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(if (selected) "✓ $label" else label, style = MaterialTheme.typography.bodyMedium) },
        shape = MaterialTheme.shapes.small,
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = accent,
            selectedLabelColor = onAccent,
        ),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun TazzaFilterChipPreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TazzaFilterChip(selected = true, onClick = {}, label = "Pour-over")
            TazzaFilterChip(selected = false, onClick = {}, label = "Espresso")
        }
    }
}

package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_check
import org.jetbrains.compose.resources.painterResource

/** Choice chip. Selected: solid [accent] with a check mark. Unselected: tonal, no border. */
@Composable
fun TazzaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    onAccent: Color = contentColorFor(accent),
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = if (selected) ({ CheckMark(onAccent) }) else null,
        shape = MaterialTheme.shapes.small,
        border = null,
        colors =
            FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedContainerColor = accent,
                selectedLabelColor = onAccent,
            ),
    )
}

@Composable
private fun CheckMark(color: Color) {
    Icon(
        painter = painterResource(Res.drawable.ic_check),
        contentDescription = null,
        modifier = Modifier.size(FilterChipDefaults.IconSize),
        tint = color,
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

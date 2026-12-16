package dev.tazza.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.tazza.designsystem.preview.PreviewSurface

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
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = accent,
            selectedLabelColor = onAccent,
        ),
    )
}

/** A drawn check mark, so the selected state does not depend on a font glyph. */
@Composable
private fun CheckMark(color: Color) {
    Canvas(Modifier.size(FilterChipDefaults.IconSize)) {
        val path = Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.52f)
            lineTo(size.width * 0.40f, size.height * 0.76f)
            lineTo(size.width * 0.85f, size.height * 0.26f)
        }
        drawPath(path, color, style = Stroke(width = size.width * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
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

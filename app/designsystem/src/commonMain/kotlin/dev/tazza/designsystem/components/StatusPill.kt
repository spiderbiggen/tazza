package dev.tazza.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tazza.designsystem.TazzaTheme
import dev.tazza.designsystem.preview.ThemePreviews
import org.jetbrains.compose.ui.tooling.preview.Preview

enum class PillTone { Ok, Rest, Warn }

/** Bag state as text, so state never depends on colour alone ("In peak window", "Resting", "Past peak"). */
@Composable
fun StatusPill(text: String, tone: PillTone, modifier: Modifier = Modifier) {
    val base = when (tone) {
        PillTone.Ok -> TazzaTheme.extra.success
        PillTone.Warn -> TazzaTheme.extra.warning
        PillTone.Rest -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bg = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerLow, base, if (tone == PillTone.Rest) 0.10f else 0.16f)
    Surface(modifier, shape = MaterialTheme.shapes.small, color = bg) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = base,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        )
    }
}

@Preview
@Composable
private fun StatusPillPreview() {
    ThemePreviews {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill("In peak window", PillTone.Ok)
            StatusPill("Resting \u00B7 ready in 3 d", PillTone.Rest)
            StatusPill("Past peak", PillTone.Warn)
        }
    }
}

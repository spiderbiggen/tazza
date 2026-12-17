package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spiderbiggen.tazza.design.Tabular
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/** A recipe value such as "15 g dose". Numbers use the body font in bold with tabular figures. */
@Composable
fun StatValue(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            value,
            style =
                Tabular.merge(
                    MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                    )
                ),
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun StatValuePreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatValue("15 g", "dose")
            StatValue("250 g", "water")
            StatValue("94\u00B0", "temp")
            StatValue("2:45", "time")
        }
    }
}

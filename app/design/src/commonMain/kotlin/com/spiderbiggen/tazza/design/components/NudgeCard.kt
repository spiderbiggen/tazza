package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/** Info card with a curved accent line that follows the card's left contour. */
@Composable
fun NudgeCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.tertiary,
    container: Color = MaterialTheme.colorScheme.tertiaryContainer,
    content: @Composable () -> Unit,
) {
    Box(modifier.clip(MaterialTheme.shapes.medium).background(accent)) {
        Box(
            Modifier.padding(start = 4.dp)
                .fillMaxWidth()
                .background(container)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            content()
        }
    }
}

@PreviewLightDark
@Composable
private fun NudgeCardPreview() {
    PreviewSurface {
        NudgeCard {
            Column {
                Text("Grind finer: try 22 clicks", fontWeight = FontWeight.Bold)
                Text("Sour usually means under-extracted.")
            }
        }
    }
}

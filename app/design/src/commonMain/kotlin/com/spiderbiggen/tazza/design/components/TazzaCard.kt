package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/** Filled tonal card, no border. [raised] steps one container up. */
@Composable
fun TazzaCard(
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val container =
        color
            ?: if (raised) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = container, content = content)
}

@PreviewLightDark
@Composable
private fun TazzaCardPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TazzaCard { Text("Card", Modifier.padding(16.dp)) }
            TazzaCard(raised = true) { Text("Raised card", Modifier.padding(16.dp)) }
        }
    }
}

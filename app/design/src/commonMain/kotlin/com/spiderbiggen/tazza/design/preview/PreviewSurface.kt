package com.spiderbiggen.tazza.design.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme

/**
 * Wraps a preview in [TazzaTheme] and a surface. The theme follows the preview's UI mode
 * (`@PreviewLightDark`).
 */
@Composable
internal fun PreviewSurface(content: @Composable () -> Unit) {
    TazzaTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Box(Modifier.padding(16.dp)) { content() }
        }
    }
}

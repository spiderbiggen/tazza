package dev.tazza.designsystem.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tazza.designsystem.TazzaTheme

/** Renders [content] in the dark theme, then in the light theme, so one preview shows both. */
@Composable
internal fun ThemePreviews(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(true, false).forEach { dark ->
            TazzaTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Box(Modifier.padding(16.dp)) { content() }
                }
            }
        }
    }
}

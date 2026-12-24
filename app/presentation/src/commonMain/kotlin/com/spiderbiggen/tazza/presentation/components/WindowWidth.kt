package com.spiderbiggen.tazza.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/** How much fits next to each other in the window, with the limits of Material. */
internal enum class WindowWidth {
    Compact,
    Medium,
    Expanded,
}

@Composable
internal fun currentWindowWidth(): WindowWidth {
    val width = LocalWindowInfo.current.containerDpSize.width
    return when {
        width < 600.dp -> WindowWidth.Compact
        width < 840.dp -> WindowWidth.Medium
        else -> WindowWidth.Expanded
    }
}

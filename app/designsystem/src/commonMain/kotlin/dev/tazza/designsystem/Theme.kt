package dev.tazza.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily

private val LocalExtra = compositionLocalOf { extraColors(dark = true) }
private val LocalSpacing = compositionLocalOf { TazzaSpacing() }

/** Access to the tokens Material 3 does not cover. */
object TazzaTheme {
    val extra: TazzaExtraColors @Composable @ReadOnlyComposable get() = LocalExtra.current
    val spacing: TazzaSpacing @Composable @ReadOnlyComposable get() = LocalSpacing.current
}

/**
 * Wraps content in the Tazza Material 3 theme.
 * [brewMethod] sets the `tertiary` accent (recipe card, timer, ratings); `primary` stays crema.
 */
@Composable
fun TazzaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    brewMethod: BrewMethod = BrewMethod.PourOver,
    displayFont: FontFamily = FontFamily.Default,
    bodyFont: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit,
) {
    val colors = remember(darkTheme, brewMethod) { tazzaColorScheme(darkTheme, brewMethod) }
    val extra = remember(darkTheme) { extraColors(darkTheme) }
    val typography = remember(displayFont, bodyFont) { tazzaTypography(displayFont, bodyFont) }
    CompositionLocalProvider(LocalExtra provides extra, LocalSpacing provides TazzaSpacing()) {
        MaterialTheme(colorScheme = colors, shapes = TazzaShapes, typography = typography, content = content)
    }
}

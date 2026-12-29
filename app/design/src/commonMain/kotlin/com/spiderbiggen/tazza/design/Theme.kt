package com.spiderbiggen.tazza.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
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
    val extra: TazzaExtraColors
        @Composable @ReadOnlyComposable get() = LocalExtra.current

    val spacing: TazzaSpacing
        @Composable @ReadOnlyComposable get() = LocalSpacing.current
}

/**
 * Wraps content in the Tazza Material 3 theme, with its expressive motion. [brewAccent] sets the
 * `tertiary` accent (recipe card, timer, ratings); `primary` stays crema. The caller chooses the
 * accent, for example from the current brew method. [displayFont] and [bodyFont] default to the
 * bundled Fredoka and Nunito.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TazzaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    brewAccent: BrewAccent = BrewAccent.Amber,
    displayFont: FontFamily = fredokaFontFamily(),
    bodyFont: FontFamily = nunitoFontFamily(),
    content: @Composable () -> Unit,
) {
    val colors = remember(darkTheme, brewAccent) { tazzaColorScheme(darkTheme, brewAccent) }
    val extra = remember(darkTheme) { extraColors(darkTheme) }
    val typography = remember(displayFont, bodyFont) { tazzaTypography(displayFont, bodyFont) }
    CompositionLocalProvider(LocalExtra provides extra, LocalSpacing provides TazzaSpacing()) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            shapes = TazzaShapes,
            typography = typography,
            content = content,
        )
    }
}

package com.spiderbiggen.tazza.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Crema, the app chrome accent. */
internal val Crema = Color(0xFFE0A265)

private val EspressoBrown = Color(0xFF2A1608)

/**
 * Accent colours for the `tertiary` role, named by hue so the design layer needs no domain types.
 * In the light theme they are mixed toward espresso brown for contrast. Mapping a brew method to an
 * accent belongs to the presentation layer.
 */
enum class BrewAccent(val raw: Color) {
    Amber(Color(0xFFE3B25A)),
    Orange(Color(0xFFD9824A)),
    Rose(Color(0xFFD4796B)),
    Sage(Color(0xFF9DB07A)),
}

/**
 * Raw roast colours, one per [RoastShade] in scale order. The meter shows the level without relying
 * on colour.
 */
private val RoastRaw =
    mapOf(
        RoastShade.Light to Color(0xFFE4BE72),
        RoastShade.MediumLight to Color(0xFFD6A05C),
        RoastShade.Medium to Color(0xFFC48650),
        RoastShade.MediumDark to Color(0xFFB07049),
        RoastShade.Dark to Color(0xFF9A5E45),
    )

internal fun accent(raw: Color, dark: Boolean): Color =
    if (dark) raw else lerp(EspressoBrown, raw, 0.58f)

/** Colours Material 3 has no role for. */
data class TazzaExtraColors(
    val success: Color,
    val warning: Color,
    val onAccent: Color,
    /** One colour per [RoastShade], already adjusted for the current theme. */
    val roast: Map<RoastShade, Color>,
)

internal fun extraColors(dark: Boolean) =
    TazzaExtraColors(
        success = if (dark) Color(0xFF7FBF8A) else Color(0xFF3F7A4B),
        warning = if (dark) Color(0xFFE0B15A) else Color(0xFF9A6414),
        onAccent = if (dark) Color(0xFF2B1708) else Color(0xFFFFF8F0),
        roast = RoastRaw.mapValues { (_, raw) -> accent(raw, dark) },
    )

internal fun tazzaColorScheme(dark: Boolean, brewAccent: BrewAccent): ColorScheme {
    val primary = accent(Crema, dark)
    val brew = accent(brewAccent.raw, dark)
    return if (dark) {
        // Charcoal with a hint of warmth, so the accents bring the colour.
        val low = Color(0xFF1B1A19)
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF2B1708),
            primaryContainer = lerp(low, primary, 0.20f),
            onPrimaryContainer = Color(0xFFEFEAE5),
            secondary = Color(0xFFB3ABA4),
            onSecondary = Color(0xFF2B1708),
            secondaryContainer = Color(0xFF302E2C),
            onSecondaryContainer = Color(0xFFEFEAE5),
            tertiary = brew,
            onTertiary = Color(0xFF2B1708),
            tertiaryContainer = lerp(low, brew, 0.20f),
            onTertiaryContainer = Color(0xFFEFEAE5),
            background = Color(0xFF131211),
            onBackground = Color(0xFFEFEAE5),
            surface = Color(0xFF131211),
            onSurface = Color(0xFFEFEAE5),
            surfaceVariant = Color(0xFF252322),
            onSurfaceVariant = Color(0xFFB3ABA4),
            surfaceContainerLowest = Color(0xFF0E0D0C),
            surfaceContainerLow = low,
            surfaceContainer = Color(0xFF252322),
            surfaceContainerHigh = Color(0xFF2B2927),
            surfaceContainerHighest = Color(0xFF302E2C),
            outline = Color(0xFF8A837D),
            outlineVariant = Color(0xFF45413E),
            error = Color(0xFFE5806E),
            onError = Color(0xFF2B1708),
        )
    } else {
        val low = Color(0xFFF5ECE1)
        lightColorScheme(
            primary = primary,
            onPrimary = Color(0xFFFFF8F0),
            primaryContainer = lerp(low, primary, 0.20f),
            onPrimaryContainer = Color(0xFF2A1E16),
            secondary = Color(0xFF6B5848),
            onSecondary = Color(0xFFFFF8F0),
            secondaryContainer = Color(0xFFE3D4C2),
            onSecondaryContainer = Color(0xFF2A1E16),
            tertiary = brew,
            onTertiary = Color(0xFFFFF8F0),
            tertiaryContainer = lerp(low, brew, 0.20f),
            onTertiaryContainer = Color(0xFF2A1E16),
            background = Color(0xFFFBF5EE),
            onBackground = Color(0xFF2A1E16),
            surface = Color(0xFFFBF5EE),
            onSurface = Color(0xFF2A1E16),
            surfaceVariant = Color(0xFFEDE1D2),
            onSurfaceVariant = Color(0xFF6B5848),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = low,
            surfaceContainer = Color(0xFFEDE1D2),
            surfaceContainerHigh = Color(0xFFE8DACA),
            surfaceContainerHighest = Color(0xFFE3D4C2),
            outline = Color(0xFF7F6D5E),
            outlineVariant = Color(0xFFD6C6B4),
            error = Color(0xFFB3412F),
            onError = Color(0xFFFFF8F0),
        )
    }
}

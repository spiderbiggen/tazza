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
 * Accent colours for the `tertiary` role, named by hue so the design layer knows no domain models. In the light theme
 * they are mixed toward espresso brown for contrast. Mapping a brew method to an accent belongs to the presentation
 * layer.
 */
enum class BrewAccent(val raw: Color) {
    Amber(Color(0xFFE3B25A)),
    Orange(Color(0xFFD9824A)),
    Rose(Color(0xFFD4796B)),
    Sage(Color(0xFF9DB07A)),
}

/** Number of steps on the roast scale, from step 0 (light) to the last step (dark). */
const val ROAST_STEPS = 5

/** Clamps a roast step into 0 until [ROAST_STEPS]. */
internal fun clampRoastStep(step: Int): Int = step.coerceIn(0, ROAST_STEPS - 1)

/** Raw roast colours, light to dark. The meter shows the step without relying on colour. */
private val RoastRaw = listOf(
    Color(0xFFE4BE72),
    Color(0xFFD6A05C),
    Color(0xFFC48650),
    Color(0xFFB07049),
    Color(0xFF9A5E45),
)

internal fun accent(raw: Color, dark: Boolean): Color = if (dark) raw else lerp(EspressoBrown, raw, 0.58f)

/** Colours Material 3 has no role for. */
data class TazzaExtraColors(
    val success: Color,
    val warning: Color,
    val onAccent: Color,
    /** One colour per roast step ([ROAST_STEPS]), already adjusted for the current theme. */
    val roast: List<Color>,
)

internal fun extraColors(dark: Boolean) = TazzaExtraColors(
    success = if (dark) Color(0xFF7FBF8A) else Color(0xFF3F7A4B),
    warning = if (dark) Color(0xFFE0B15A) else Color(0xFF9A6414),
    onAccent = if (dark) Color(0xFF2B1708) else Color(0xFFFFF8F0),
    roast = RoastRaw.map { accent(it, dark) },
)

internal fun tazzaColorScheme(dark: Boolean, brewAccent: BrewAccent): ColorScheme {
    val primary = accent(Crema, dark)
    val brew = accent(brewAccent.raw, dark)
    return if (dark) {
        val low = Color(0xFF1F1814)
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF2B1708),
            primaryContainer = lerp(low, primary, 0.20f),
            onPrimaryContainer = Color(0xFFF2E7DB),
            secondary = Color(0xFFB8A797),
            onSecondary = Color(0xFF2B1708),
            secondaryContainer = Color(0xFF352A22),
            onSecondaryContainer = Color(0xFFF2E7DB),
            tertiary = brew,
            onTertiary = Color(0xFF2B1708),
            tertiaryContainer = lerp(low, brew, 0.20f),
            onTertiaryContainer = Color(0xFFF2E7DB),
            background = Color(0xFF16100D),
            onBackground = Color(0xFFF2E7DB),
            surface = Color(0xFF16100D),
            onSurface = Color(0xFFF2E7DB),
            surfaceVariant = Color(0xFF2A211B),
            onSurfaceVariant = Color(0xFFB8A797),
            surfaceContainerLowest = Color(0xFF110B09),
            surfaceContainerLow = low,
            surfaceContainer = Color(0xFF2A211B),
            surfaceContainerHigh = Color(0xFF30261F),
            surfaceContainerHighest = Color(0xFF352A22),
            outline = Color(0xFF8C7C6E),
            outlineVariant = Color(0xFF4A3C32),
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

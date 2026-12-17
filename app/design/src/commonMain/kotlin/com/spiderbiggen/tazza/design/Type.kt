package com.spiderbiggen.tazza.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Type scale. [display] (Fredoka) is for display, headline, title and the timer; [body] (Nunito) is
 * for text, labels and data values.
 */
internal fun tazzaTypography(display: FontFamily, body: FontFamily): Typography {
    val base = Typography()
    return base.copy(
        // Slots without a design override keep the Material sizes but use the Tazza families.
        displayMedium = base.displayMedium.copy(fontFamily = display),
        displaySmall = base.displaySmall.copy(fontFamily = display),
        headlineLarge = base.headlineLarge.copy(fontFamily = display),
        headlineSmall = base.headlineSmall.copy(fontFamily = display),
        titleSmall = base.titleSmall.copy(fontFamily = body),
        labelMedium = base.labelMedium.copy(fontFamily = body),
        displayLarge =
            TextStyle(
                fontFamily = display,
                fontWeight = FontWeight.Medium,
                fontSize = 48.sp,
                lineHeight = 52.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = display,
                fontWeight = FontWeight.Medium,
                fontSize = 28.sp,
                lineHeight = 34.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = display,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                lineHeight = 26.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            ),
        bodyLarge = TextStyle(fontFamily = body, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = body, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = body, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge =
            TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = body,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.08.em,
            ),
    )
}

/** Tabular figures for values that change or line up: grams, clicks, temperature, timer. */
internal val Tabular = TextStyle(fontFeatureSettings = "tnum")

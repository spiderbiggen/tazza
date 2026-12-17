package com.spiderbiggen.tazza.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.fredoka
import com.spiderbiggen.tazza.design.resources.nunito
import org.jetbrains.compose.resources.Font

/**
 * Fredoka (display, headlines, timer), loaded from the bundled variable font for the weights the
 * type scale uses.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun fredokaFontFamily(): FontFamily =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium).map { weight ->
            Font(
                Res.font.fredoka,
                weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        }
    )

/**
 * Nunito (body, labels, data values), loaded from the bundled variable font for the weights the
 * type scale uses.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun nunitoFontFamily(): FontFamily =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.Bold).map { weight ->
            Font(
                Res.font.nunito,
                weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        }
    )

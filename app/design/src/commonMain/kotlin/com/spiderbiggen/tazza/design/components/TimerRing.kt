package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/**
 * The [time] of a timer with a [caption] below it, in a ring that is filled for [progress] from 0
 * to 1. It takes the brew accent.
 */
@Composable
fun TimerRing(
    progress: Float,
    time: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val fill = MaterialTheme.colorScheme.tertiary
    Box(modifier.size(216.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
            val inset = Offset(stroke.width / 2, stroke.width / 2)
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, FULL_CIRCLE, false, inset, arc, style = stroke)
            if (progress > 0) {
                val sweep = FULL_CIRCLE * progress.coerceAtMost(1f)
                drawArc(fill, TOP, sweep, false, inset, arc, style = stroke)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TimerDigits(time)
            caption?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Every digit has a cell of the same width, so the time does not move while it runs. */
@Composable
private fun TimerDigits(time: String) {
    val style = MaterialTheme.typography.displayLarge
    val cell = with(LocalDensity.current) { (style.fontSize * DIGIT_WIDTH).toDp() }
    Row(Modifier.clearAndSetSemantics { text = AnnotatedString(time) }) {
        time.forEach { char ->
            Text(
                char.toString(),
                if (char.isDigit()) Modifier.widthIn(min = cell) else Modifier,
                textAlign = TextAlign.Center,
                style = style,
            )
        }
    }
}

private const val FULL_CIRCLE = 360f
private const val TOP = -90f

/** The width of the widest digit, relative to the font size. */
private const val DIGIT_WIDTH = 0.64f

@PreviewLightDark
@PreviewFontScale
@Composable
private fun TimerRingPreview() {
    PreviewSurface { TimerRing(0.4f, "1:11", caption = "of 2:45") }
}

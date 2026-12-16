package dev.tazza.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tazza.designsystem.RoastLevel
import dev.tazza.designsystem.TazzaTheme
import dev.tazza.designsystem.preview.PreviewSurface

/**
 * Bean thumbnail: a bean glyph on a tint of the roast colour. Pass [photo] to replace the glyph with the bean's
 * single optional photo.
 */
@Composable
fun BeanThumb(
    roast: RoastLevel,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    photo: (@Composable () -> Unit)? = null,
) {
    val roastColor = TazzaTheme.extra.roast[roast.ordinal]
    val tint = lerp(MaterialTheme.colorScheme.surfaceContainerLow, roastColor, 0.24f)
    Box(
        modifier.size(size).clip(if (size > 60.dp) MaterialTheme.shapes.large else MaterialTheme.shapes.medium).background(tint),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) photo() else Box(Modifier.size(size * 0.56f).drawBehind {
            val w = this.size.width
            val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
            rotate(40f) {
                drawOval(roastColor, topLeft = Offset(w * 0.2f, w * 0.0f), size = Size(w * 0.6f, w * 1.0f), style = stroke)
            }
            val p = Path().apply {
                moveTo(w * 0.7f, w * 0.2f)
                cubicTo(w * 0.35f, w * 0.35f, w * 0.65f, w * 0.5f, w * 0.5f, w * 0.52f)
                cubicTo(w * 0.4f, w * 0.55f, w * 0.5f, w * 0.75f, w * 0.25f, w * 0.8f)
            }
            drawPath(p, roastColor, style = stroke)
        })
    }
}

@PreviewLightDark
@Composable
private fun BeanThumbPreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BeanThumb(RoastLevel.Light)
            BeanThumb(RoastLevel.Medium)
            BeanThumb(RoastLevel.Dark)
            BeanThumb(RoastLevel.Medium, size = 72.dp)
        }
    }
}

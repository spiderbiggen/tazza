package dev.tazza.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tazza.designsystem.preview.PreviewSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Rating of 0 to 5 stars in the brew accent. */
@Composable
fun RatingStars(rating: Int, modifier: Modifier = Modifier, size: Dp = 14.dp, color: Color = MaterialTheme.colorScheme.tertiary) {
    val stars = rating.coerceIn(0, 5)
    val empty = color.copy(alpha = 0.25f)
    Row(modifier.semantics { contentDescription = "$stars of 5" }, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        for (i in 1..5) {
            Box(Modifier.size(size).drawBehind {
                val c = if (i <= stars) color else empty
                val path = Path()
                val r = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f + r * 0.06f)
                for (k in 0 until 10) {
                    val rad = if (k % 2 == 0) r else r * 0.45f
                    val a = -PI / 2 + k * PI / 5
                    val p = Offset(center.x + (rad * cos(a)).toFloat(), center.y + (rad * sin(a)).toFloat())
                    if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                path.close()
                drawPath(path, c)
            })
        }
    }
}

@PreviewLightDark
@Composable
private fun RatingStarsPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingStars(rating = 4)
            RatingStars(rating = 2)
        }
    }
}

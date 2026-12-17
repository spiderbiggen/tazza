package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_star
import org.jetbrains.compose.resources.painterResource

private const val MAX_STARS = 5

/** Rating of 0 to 5 stars in the brew accent. */
@Composable
fun RatingStars(
    rating: Int,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    color: Color = MaterialTheme.colorScheme.tertiary,
) {
    val stars = clampRating(rating)
    val empty = color.copy(alpha = 0.25f)
    Row(
        modifier.semantics { contentDescription = "$stars of $MAX_STARS" },
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        for (i in 1..MAX_STARS) {
            Icon(
                painter = painterResource(Res.drawable.ic_star),
                contentDescription = null,
                modifier = Modifier.size(size),
                tint = if (i <= stars) color else empty,
            )
        }
    }
}

/** Clamps a rating to the number of stars shown, 0 to 5. */
internal fun clampRating(rating: Int): Int = rating.coerceIn(0, MAX_STARS)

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

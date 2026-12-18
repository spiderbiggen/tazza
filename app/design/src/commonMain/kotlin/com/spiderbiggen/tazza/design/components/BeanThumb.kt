package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_bean
import com.spiderbiggen.tazza.domain.models.RoastLevel
import org.jetbrains.compose.resources.painterResource

/**
 * Bean thumbnail: a bean glyph on a tint of the colour for [roast]. Pass [photo] to replace the
 * glyph with the bean's single optional photo.
 */
@Composable
fun BeanThumb(
    roast: RoastLevel,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    photo: (@Composable () -> Unit)? = null,
) {
    val roastColor = TazzaTheme.extra.roast.getValue(roast)
    val tint = lerp(MaterialTheme.colorScheme.surfaceContainerLow, roastColor, 0.24f)
    Box(
        modifier
            .size(size)
            .clip(if (size > 60.dp) MaterialTheme.shapes.large else MaterialTheme.shapes.medium)
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            photo()
        } else {
            Icon(
                painter = painterResource(Res.drawable.ic_bean),
                contentDescription = null,
                modifier = Modifier.size(size * 0.56f),
                tint = roastColor,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BeanThumbPreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BeanThumb(roast = RoastLevel.Light)
            BeanThumb(roast = RoastLevel.Medium)
            BeanThumb(roast = RoastLevel.Dark)
            BeanThumb(roast = RoastLevel.Medium, size = 72.dp)
        }
    }
}

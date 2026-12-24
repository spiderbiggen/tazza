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
import com.spiderbiggen.tazza.design.RoastShade
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_bean
import org.jetbrains.compose.resources.painterResource

/**
 * Bean thumbnail: a bean glyph on a tint of the colour for [roast], or on a neutral tint when the
 * roast is not known (null). Pass [photo] to put the bean's single optional photo in its place. It
 * gets the glyph, to show while the photo is not there.
 */
@Composable
fun BeanThumb(
    roast: RoastShade?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    photo: (@Composable (glyph: @Composable () -> Unit) -> Unit)? = null,
) {
    val color =
        roast?.let(TazzaTheme.extra.roast::getValue) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val tint = lerp(MaterialTheme.colorScheme.surfaceContainerLow, color, 0.24f)
    Box(
        modifier
            .size(size)
            .clip(if (size > 60.dp) MaterialTheme.shapes.large else MaterialTheme.shapes.medium)
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        val glyph: @Composable () -> Unit = {
            Icon(
                painter = painterResource(Res.drawable.ic_bean),
                contentDescription = null,
                modifier = Modifier.size(size * 0.56f),
                tint = color,
            )
        }
        if (photo != null) photo(glyph) else glyph()
    }
}

@PreviewLightDark
@Composable
private fun BeanThumbPreview() {
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BeanThumb(roast = RoastShade.Light)
            BeanThumb(roast = RoastShade.Medium)
            BeanThumb(roast = RoastShade.Dark)
            BeanThumb(roast = RoastShade.Medium, size = 72.dp)
            BeanThumb(roast = null)
        }
    }
}

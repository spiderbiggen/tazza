package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.RoastShade
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/**
 * Five-segment roast meter, readable without colour. [roast] fills segments from light (one) to
 * dark (five). [contentDescription] is read by screen readers, for example "Medium roast".
 */
@Composable
fun RoastMeter(roast: RoastShade, contentDescription: String, modifier: Modifier = Modifier) {
    val color = TazzaTheme.extra.roast.getValue(roast)
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier.semantics { this.contentDescription = contentDescription },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(ROAST_SEGMENTS) { i ->
            Box(
                Modifier.size(width = 12.dp, height = 6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isSegmentFilled(i, roast)) color else empty)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun RoastMeterPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RoastMeter(roast = RoastShade.Light, contentDescription = "Light roast")
            RoastMeter(roast = RoastShade.Medium, contentDescription = "Medium roast")
            RoastMeter(roast = RoastShade.Dark, contentDescription = "Dark roast")
        }
    }
}

/** The meter has one segment per step on the roast scale. */
internal val ROAST_SEGMENTS = RoastShade.entries.size

/** Segments from the first up to and including the one for [roast] are filled. */
internal fun isSegmentFilled(index: Int, roast: RoastShade): Boolean = index <= roast.ordinal

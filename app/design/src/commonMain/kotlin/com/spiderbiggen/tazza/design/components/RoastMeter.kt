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
import com.spiderbiggen.tazza.design.ROAST_STEPS
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.clampRoastStep
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/**
 * Five-segment roast meter, readable without colour. [step] runs from 0 (light) to 4 (dark) and is coerced into that
 * range. [contentDescription] is read by screen readers, for example "Medium roast".
 */
@Composable
fun RoastMeter(step: Int, contentDescription: String, modifier: Modifier = Modifier) {
    val filled = clampRoastStep(step)
    val color = TazzaTheme.extra.roast[filled]
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier.semantics { this.contentDescription = contentDescription },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(ROAST_STEPS) { i ->
            Box(Modifier.size(width = 12.dp, height = 6.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= filled) color else empty))
        }
    }
}

@PreviewLightDark
@Composable
private fun RoastMeterPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RoastMeter(step = 0, contentDescription = "Light roast")
            RoastMeter(step = 2, contentDescription = "Medium roast")
            RoastMeter(step = 4, contentDescription = "Dark roast")
        }
    }
}

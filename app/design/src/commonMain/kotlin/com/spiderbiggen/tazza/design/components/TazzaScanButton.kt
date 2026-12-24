package com.spiderbiggen.tazza.design.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_scan
import org.jetbrains.compose.resources.painterResource

/**
 * Button at the end of a field that scans a barcode into it. Screen readers read
 * [contentDescription].
 */
@Composable
fun TazzaScanButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick, modifier, enabled) {
        Icon(painterResource(Res.drawable.ic_scan), contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun TazzaScanButtonPreview() {
    PreviewSurface { TazzaScanButton(onClick = {}, contentDescription = "Scan barcode") }
}

package com.spiderbiggen.tazza.design.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_close
import org.jetbrains.compose.resources.painterResource

/** Button with a cross at the end of a field. Screen readers read [contentDescription]. */
@Composable
fun TazzaClearButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick, modifier) {
        Icon(painterResource(Res.drawable.ic_close), contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun TazzaClearButtonPreview() {
    PreviewSurface { TazzaClearButton(onClick = {}, contentDescription = "Clear") }
}

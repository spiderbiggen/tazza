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

/**
 * Button with a cross to clear a field or to remove a part of a form. Screen readers read
 * [contentDescription].
 */
@Composable
fun TazzaClearButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick, modifier, enabled) {
        Icon(painterResource(Res.drawable.ic_close), contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun TazzaClearButtonPreview() {
    PreviewSurface { TazzaClearButton(onClick = {}, contentDescription = "Clear") }
}

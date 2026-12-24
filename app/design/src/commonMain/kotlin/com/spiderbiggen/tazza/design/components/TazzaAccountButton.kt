package com.spiderbiggen.tazza.design.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_account
import org.jetbrains.compose.resources.painterResource

/**
 * Button with a person that leads to the login of the user. Screen readers read
 * [contentDescription].
 */
@Composable
fun TazzaAccountButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick, modifier) {
        Icon(painterResource(Res.drawable.ic_account), contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun TazzaAccountButtonPreview() {
    PreviewSurface { TazzaAccountButton(onClick = {}, contentDescription = "Account") }
}

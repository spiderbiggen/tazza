package com.spiderbiggen.tazza.design.components

import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_add
import org.jetbrains.compose.resources.painterResource

/**
 * Round button with a plus for the app bar, or beside the heading of what it adds to. Screen
 * readers read [contentDescription].
 */
@Composable
fun TazzaAddButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
    ) {
        Icon(painterResource(Res.drawable.ic_add), contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun TazzaAddButtonPreview() {
    PreviewSurface { TazzaAddButton(onClick = {}, contentDescription = "Add") }
}

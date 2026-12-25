package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_add
import org.jetbrains.compose.resources.painterResource

/**
 * Small button for an action inside a card, a list or a form that has no icon that is clear by
 * itself. With [hasPlus] it adds something.
 */
@Composable
fun TazzaTonalButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hasPlus: Boolean = false,
) {
    FilledTonalButton(
        onClick,
        modifier,
        enabled,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (hasPlus) {
            Icon(painterResource(Res.drawable.ic_add), null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(label)
    }
}

@PreviewLightDark
@Composable
private fun TazzaTonalButtonPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TazzaTonalButton("Finish bag", {})
            TazzaTonalButton("Finish bag", {}, enabled = false)
            TazzaTonalButton("Add step", {}, Modifier.fillMaxWidth(), hasPlus = true)
        }
    }
}

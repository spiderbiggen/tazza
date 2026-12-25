package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_add
import com.spiderbiggen.tazza.design.resources.ic_expand
import com.spiderbiggen.tazza.design.resources.ic_next
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Row at the end of a list to add what is not in it. */
@Composable
fun TazzaAddRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
) {
    ActionRow(onClick, modifier, enabled, contentPadding) {
        RowIcon(Res.drawable.ic_add)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Row at the end of a list that shows more of it, or less when it [isExpanded]. */
@Composable
fun TazzaExpandRow(
    text: String,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
) {
    ActionRow(onClick, modifier, enabled, contentPadding) {
        RowIcon(Res.drawable.ic_expand, Modifier.rotate(if (isExpanded) 180f else 0f))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Row that opens another screen. */
@Composable
fun TazzaLinkRow(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ActionRow(onClick, modifier) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        RowIcon(Res.drawable.ic_next)
    }
}

@Composable
private fun ActionRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(contentPadding)
            .alpha(if (enabled) 1f else 0.38f),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The text next to it says what the row does. */
@Composable
private fun RowIcon(icon: DrawableResource, modifier: Modifier = Modifier) {
    Icon(painterResource(icon), null, modifier, MaterialTheme.colorScheme.primary)
}

@PreviewLightDark
@Composable
private fun TazzaActionRowPreview() {
    PreviewSurface {
        Column {
            TazzaAddRow("Not listed? Add the model", {})
            TazzaAddRow("Not listed? Add the model", {}, enabled = false)
            TazzaExpandRow("Show 2 other products", isExpanded = false, {})
            TazzaExpandRow("Hide other products", isExpanded = true, {})
            TazzaLinkRow("All recipes", {})
        }
    }
}

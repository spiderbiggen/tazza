package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.spiderbiggen.tazza.design.TazzaTheme

/** The [name] that titles a row. */
@Composable
internal fun RowTitle(name: String) {
    Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
}

/** Less important text of a row or card. */
@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Line between two rows of a list. */
@Composable
internal fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = TazzaTheme.spacing.lg))
}

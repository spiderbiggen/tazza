package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.StatValue
import com.spiderbiggen.tazza.design.components.TazzaAddButton

/** The [name] that titles a row. */
@Composable
internal fun RowTitle(name: String) {
    Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
}

/** The [title] of a part of a list, with a [hint] below it. With [onAdd] it adds to that part. */
@Composable
internal fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    addLabel: String = "",
    onAdd: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = TazzaTheme.spacing.lg)
            .padding(top = TazzaTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            hint?.let { Muted(it) }
        }
        onAdd?.let { TazzaAddButton(it, addLabel) }
    }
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

/** One [value] of what a screen is about, with its [label] in front of it. */
@Composable
internal fun Fact(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
    ) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(2f))
    }
}

/** A number of a recipe or brew, read out together with its [label]. */
@Composable
internal fun Stat(value: String, label: String) {
    StatValue(value, label, Modifier.semantics(mergeDescendants = true) {})
}

/** Line between two rows of a list. */
@Composable
internal fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = TazzaTheme.spacing.lg))
}

package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.BeanThumb
import com.spiderbiggen.tazza.design.components.RoastMeter
import com.spiderbiggen.tazza.design.components.TazzaTag
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.label_flavour
import com.spiderbiggen.tazza.presentation.resources.label_process
import com.spiderbiggen.tazza.presentation.resources.label_variety
import com.spiderbiggen.tazza.presentation.resources.roast_description
import org.jetbrains.compose.resources.stringResource

/** Name of the roaster, for the app bar of a screen about a bean. */
@Composable
internal fun RoasterTitle(name: String) {
    Text(
        name.uppercase(),
        // Some screen readers spell out capitals, so give them the plain name.
        Modifier.semantics { contentDescription = name },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** Everything known about a bean, with room for its [status] below the name. */
@Composable
internal fun BeanFacts(
    detail: BeanDetail,
    modifier: Modifier = Modifier,
    status: @Composable () -> Unit = {},
) {
    val bean = detail.bean
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg)) {
            BeanThumb(roast = bean.roastLevel?.toRoastShade(), size = 72.dp)
            Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
                Text(
                    bean.name,
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                bean.originText()?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                bean.roastLevel?.let { LabelledRoast(it) }
                status()
            }
        }
        if (bean.flavorNotes.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
            ) {
                bean.flavorNotes.forEach { TazzaTag(it) }
            }
        }
        bean.process?.let { Fact(stringResource(Res.string.label_process), it) }
        bean.variety?.let { Fact(stringResource(Res.string.label_variety), it) }
        if (detail.flavorTagNames.isNotEmpty()) {
            Fact(stringResource(Res.string.label_flavour), detail.flavorTagNames.joinToString(", "))
        }
    }
}

@Composable
private fun LabelledRoast(roast: RoastLevel) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoastMeter(
            roast = roast.toRoastShade(),
            contentDescription = stringResource(Res.string.roast_description, roast.label()),
        )
        // The meter's description already says this.
        Text(
            roast.label(),
            Modifier.clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
    ) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(2f))
    }
}

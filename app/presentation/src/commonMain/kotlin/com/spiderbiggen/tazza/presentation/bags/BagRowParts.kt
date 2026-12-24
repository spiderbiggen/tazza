package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RoastMeter
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.presentation.beans.label
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.roast_description
import org.jetbrains.compose.resources.stringResource

/** Name of a bean as the title of a row. */
@Composable
internal fun BeanName(name: String) {
    Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
}

/** The roast meter of [bean], if its roast is known. */
@Composable
internal fun BeanRoast(bean: Bean) {
    bean.roastLevel?.let { roast ->
        RoastMeter(
            roast = roast.toRoastShade(),
            contentDescription = stringResource(Res.string.roast_description, roast.label()),
        )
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

/** Line between two rows of a list. */
@Composable
internal fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = TazzaTheme.spacing.lg))
}

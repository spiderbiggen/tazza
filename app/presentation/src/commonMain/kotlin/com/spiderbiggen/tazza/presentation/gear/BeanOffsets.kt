package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.offset_higher
import com.spiderbiggen.tazza.presentation.resources.offset_hint
import com.spiderbiggen.tazza.presentation.resources.offset_lower
import com.spiderbiggen.tazza.presentation.resources.offsets_title
import kotlin.math.abs
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** How far each of the [beans] is from the usual setting in [field]. */
@Composable
internal fun BeanOffsets(field: UsualGrindField, beans: List<Bean>, enabled: Boolean) {
    Column {
        Text(
            stringResource(Res.string.offsets_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Muted(stringResource(Res.string.offset_hint))
        beans.forEach { bean ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(bean.name, Modifier.weight(1f))
                StepButton("\u2212", Res.string.offset_lower, field, bean, -1, enabled)
                Text(formatOffset(field.offset(bean.id)))
                StepButton("+", Res.string.offset_higher, field, bean, 1, enabled)
            }
        }
    }
}

@Composable
private fun StepButton(
    symbol: String,
    description: StringResource,
    field: UsualGrindField,
    bean: Bean,
    step: Int,
    enabled: Boolean,
) {
    val next = field.nextOffset(bean.id, step)
    val spoken = stringResource(description, field.grind.method.name, bean.name)
    TextButton(
        { next?.let { field.setOffset(bean.id, it) } },
        Modifier.semantics { contentDescription = spoken },
        enabled = enabled && next != null,
    ) {
        Text(symbol)
    }
}

/** Writes an offset with its sign, for example "+2". */
internal fun formatOffset(offset: Double): String {
    val sign =
        when {
            offset > 0 -> "+"
            offset < 0 -> "\u2212"
            else -> ""
        }
    return sign + formatNumber(abs(offset))
}

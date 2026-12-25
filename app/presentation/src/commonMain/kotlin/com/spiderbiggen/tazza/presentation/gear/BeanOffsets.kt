package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaStepper
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.offset_higher
import com.spiderbiggen.tazza.presentation.resources.offset_hint
import com.spiderbiggen.tazza.presentation.resources.offset_lower
import com.spiderbiggen.tazza.presentation.resources.offsets_title
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

/** How far each of the [beans] is from the usual setting in [field]. */
@Composable
internal fun BeanOffsets(field: UsualGrindField, beans: List<Bean>, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        Text(
            stringResource(Res.string.offsets_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Muted(stringResource(Res.string.offset_hint))
        beans.forEach { bean ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(bean.name, Modifier.weight(1f))
                val method = field.grind.method.name
                val (lower, higher) = field.nextOffset(bean.id, -1) to field.nextOffset(bean.id, 1)
                TazzaStepper(
                    formatOffset(field.offset(bean.id)),
                    onDecrease = { lower?.let { field.setOffset(bean.id, it) } },
                    onIncrease = { higher?.let { field.setOffset(bean.id, it) } },
                    stringResource(Res.string.offset_lower, method, bean.name),
                    stringResource(Res.string.offset_higher, method, bean.name),
                    canDecrease = enabled && lower != null,
                    canIncrease = enabled && higher != null,
                )
            }
        }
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

package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaStepper
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.grind_decrease
import com.spiderbiggen.tazza.presentation.resources.grind_increase
import com.spiderbiggen.tazza.presentation.resources.grind_range
import org.jetbrains.compose.resources.stringResource

/**
 * One grinder dial: a value to type or step through, inside [range]. Screen readers call it
 * [description], for a screen with several of them.
 */
@Composable
internal fun Dial(
    label: String,
    state: TextFieldState,
    range: DialRange,
    enabled: Boolean,
    onStep: (String) -> Unit,
    description: String = label,
) {
    val value = state.text.toString()
    val number = parseNumber(value)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    Res.string.grind_range,
                    formatNumber(range.min),
                    formatNumber(range.max),
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TazzaStepper(
            state = state,
            onDecrease = { number?.let { onStep(formatNumber(range.stepDown(it))) } },
            onIncrease = { number?.let { onStep(formatNumber(range.stepUp(it))) } },
            valueDescription = description,
            decreaseDescription =
                stringResource(Res.string.grind_decrease, description.lowercase()),
            increaseDescription =
                stringResource(Res.string.grind_increase, description.lowercase()),
            canDecrease = number != null && number > range.min,
            canIncrease = number != null && number < range.max,
            isError = value.isNotBlank() && parseSetting(value, range) == null,
            enabled = enabled,
        )
    }
}

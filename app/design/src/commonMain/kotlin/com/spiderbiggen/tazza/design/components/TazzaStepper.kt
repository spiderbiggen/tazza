package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spiderbiggen.tazza.design.Tabular
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/**
 * Minus and plus around the number in [state], which can also be typed, for grind settings. The
 * callbacks have to change [state] themselves. Screen readers read [valueDescription] for the
 * number. Use [canDecrease] and [canIncrease] to stop at the ends of a range, or while there is no
 * number to step from, and [enabled] to block every change.
 */
@Composable
fun TazzaStepper(
    state: TextFieldState,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    valueDescription: String,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    val color =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            isError -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
        }
    StepperPill(modifier) {
        StepButton("\u2212", decreaseDescription, enabled && canDecrease, onDecrease)
        BasicTextField(
            state = state,
            modifier = Modifier.width(84.dp).semantics { contentDescription = valueDescription },
            enabled = enabled,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle =
                Tabular.merge(MaterialTheme.typography.titleMedium)
                    .copy(color = color, textAlign = TextAlign.Center),
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = { field ->
                // Its own background, so an empty value still looks like something to fill in.
                Box(
                    Modifier.background(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.shapes.small,
                        )
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    field()
                }
            },
        )
        StepButton("+", increaseDescription, enabled && canIncrease, onIncrease)
    }
}

/** Minus and plus around a [value] that cannot be typed, such as an amount with its unit. */
@Composable
fun TazzaStepper(
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
) {
    StepperPill(modifier) {
        StepButton("\u2212", decreaseDescription, canDecrease, onDecrease)
        Text(
            value,
            // So the buttons stay in place when a digit is added.
            Modifier.widthIn(min = 48.dp),
            textAlign = TextAlign.Center,
            style = Tabular.merge(MaterialTheme.typography.titleMedium),
        )
        StepButton("+", increaseDescription, canIncrease, onIncrease)
    }
}

@Composable
private fun StepperPill(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        modifier,
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

/** Only the symbol, without a circle of its own: the pill and the value are edges enough. */
@Composable
private fun StepButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        Modifier.semantics { contentDescription = description },
        enabled = enabled,
        colors =
            IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Text(symbol, fontSize = 18.sp)
    }
}

@PreviewLightDark
@Composable
private fun TazzaStepperPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TazzaStepper(TextFieldState("24"), {}, {}, "Grind", "Finer", "Coarser")
            TazzaStepper(TextFieldState(""), {}, {}, "Grind", "Finer", "Coarser")
            TazzaStepper(
                TextFieldState("60"),
                {},
                {},
                "Grind",
                "Finer",
                "Coarser",
                canIncrease = false,
            )
            TazzaStepper(TextFieldState("61"), {}, {}, "Grind", "Finer", "Coarser", isError = true)
            TazzaStepper(TextFieldState("24"), {}, {}, "Grind", "Finer", "Coarser", enabled = false)
            TazzaStepper("18 g", {}, {}, "Less coffee", "More coffee")
        }
    }
}

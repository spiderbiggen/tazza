package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spiderbiggen.tazza.design.Tabular
import com.spiderbiggen.tazza.design.preview.PreviewSurface

/** Minus and plus around a value, for grind settings. */
@Composable
fun TazzaStepper(
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    decreaseDescription: String = "Decrease",
    increaseDescription: String = "Increase",
) {
    Surface(
        modifier,
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepButton("\u2212", decreaseDescription, onDecrease)
            Text(
                value,
                Modifier.width(84.dp),
                style = Tabular.merge(MaterialTheme.typography.labelLarge),
                textAlign = TextAlign.Center,
            )
            StepButton("+", increaseDescription, onIncrease)
        }
    }
}

/** Default icon button size: 40 dp container inside the 48 dp minimum touch target. */
@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        Modifier.semantics { contentDescription = description },
    ) {
        Text(symbol, fontSize = 18.sp)
    }
}

@PreviewLightDark
@Composable
private fun TazzaStepperPreview() {
    PreviewSurface {
        TazzaStepper(value = "24 clicks", onDecrease = {}, onIncrease = {})
    }
}

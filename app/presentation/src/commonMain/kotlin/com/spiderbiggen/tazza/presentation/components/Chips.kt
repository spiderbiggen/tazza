package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip

/** Chips next to each other, on as many lines as they need. */
@Composable
internal fun ChipRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        content()
    }
}

/** Chips to choose one of [options] with. */
@Composable
internal fun <T> Options(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    enabled: Boolean,
    onChoose: (T) -> Unit,
) {
    ChipRow {
        options.forEach {
            TazzaFilterChip(it == selected, { onChoose(it) }, label(it), enabled = enabled)
        }
    }
}

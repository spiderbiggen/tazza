package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.presentation.bags.label
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.deleted_bag
import com.spiderbiggen.tazza.presentation.resources.label_bag
import org.jetbrains.compose.resources.stringResource

/** The choice of one of the bags of [start], or of none by tapping the chosen one again. */
@Composable
internal fun BagField(start: BrewStart, editor: FormEditor) {
    if (start.bags.isEmpty()) return
    Labelled(stringResource(Res.string.label_bag)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            start.bags.forEach { bag ->
                val isChosen = bag.id.value == editor.form.bagId
                TazzaFilterChip(
                    selected = isChosen,
                    onClick = {
                        editor.onEdit { it.copy(bagId = if (isChosen) null else bag.id.value) }
                    },
                    label =
                        if (bag.id == start.deleted.bag) stringResource(Res.string.deleted_bag)
                        else bag.label(),
                    enabled = editor.enabled,
                )
            }
        }
    }
}

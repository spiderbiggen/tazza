package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaFilterChip
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.presentation.bags.label
import com.spiderbiggen.tazza.presentation.components.Labelled
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.label_bag
import org.jetbrains.compose.resources.stringResource

/** The choice of one of the open [bags], or of none by tapping the chosen one again. */
@Composable
internal fun BagField(bags: List<Bag>, editor: FormEditor) {
    if (bags.isEmpty()) return
    Labelled(stringResource(Res.string.label_bag)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
            bags.forEach { bag ->
                val isChosen = bag.id.value == editor.form.bagId
                TazzaFilterChip(
                    selected = isChosen,
                    onClick = {
                        editor.onEdit { it.copy(bagId = if (isChosen) null else bag.id.value) }
                    },
                    label = bag.label(),
                    enabled = editor.enabled,
                )
            }
        }
    }
}

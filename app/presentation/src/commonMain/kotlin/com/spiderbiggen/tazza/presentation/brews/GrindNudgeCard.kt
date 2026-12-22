package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.NudgeCard
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.presentation.preview.finerNudge
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.nudge_coarser
import com.spiderbiggen.tazza.presentation.resources.nudge_coarsest
import com.spiderbiggen.tazza.presentation.resources.nudge_finer
import com.spiderbiggen.tazza.presentation.resources.nudge_finest
import com.spiderbiggen.tazza.presentation.resources.nudge_same
import com.spiderbiggen.tazza.presentation.resources.nudge_title
import org.jetbrains.compose.resources.stringResource

/** The grind setting to try next and why. */
@Composable
internal fun GrindNudgeCard(nudge: GrindNudge, modifier: Modifier = Modifier) {
    NudgeCard(modifier.semantics(mergeDescendants = true) {}) {
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
            Text(
                stringResource(Res.string.nudge_title, nudge.suggested.label()),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(nudge.reason(), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GrindNudge.reason(): String {
    val reason =
        when (rating) {
            BrewRating.Sour -> if (isAtEnd) Res.string.nudge_finest else Res.string.nudge_finer
            BrewRating.Balanced -> Res.string.nudge_same
            BrewRating.Bitter ->
                if (isAtEnd) Res.string.nudge_coarsest else Res.string.nudge_coarser
        }
    return stringResource(reason, last.label())
}

@PreviewLightDark
@Composable
private fun GrindNudgeCardPreview() {
    TazzaTheme { GrindNudgeCard(finerNudge) }
}

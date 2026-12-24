package com.spiderbiggen.tazza.presentation.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.presentation.brews.formatDuration
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_size
import com.spiderbiggen.tazza.presentation.resources.step_bloom
import com.spiderbiggen.tazza.presentation.resources.step_extract
import com.spiderbiggen.tazza.presentation.resources.step_pour
import com.spiderbiggen.tazza.presentation.resources.step_pre_infuse
import com.spiderbiggen.tazza.presentation.resources.step_press
import com.spiderbiggen.tazza.presentation.resources.step_stir
import com.spiderbiggen.tazza.presentation.resources.step_stop
import com.spiderbiggen.tazza.presentation.resources.step_wait
import com.spiderbiggen.tazza.presentation.resources.timer_next
import com.spiderbiggen.tazza.presentation.resources.timer_pour_to
import com.spiderbiggen.tazza.presentation.resources.timer_scale
import com.spiderbiggen.tazza.presentation.resources.timer_step_done
import com.spiderbiggen.tazza.presentation.resources.timer_step_now
import com.spiderbiggen.tazza.presentation.resources.timer_stop_at
import com.spiderbiggen.tazza.presentation.resources.timer_until
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/** What to do in a step. */
@Composable
internal fun StepType.label(): String =
    stringResource(
        when (this) {
            StepType.Bloom -> Res.string.step_bloom
            StepType.Pour -> Res.string.step_pour
            StepType.Wait -> Res.string.step_wait
            StepType.Stir -> Res.string.step_stir
            StepType.Press -> Res.string.step_press
            StepType.PreInfuse -> Res.string.step_pre_infuse
            StepType.Extract -> Res.string.step_extract
            StepType.Stop -> Res.string.step_stop
        }
    )

/** The weight to reach, for example "Pour to 150 g". */
@Composable
private fun TimerStep.goal(): String? = toG?.let {
    stringResource(
        when (type) {
            StepType.Stop -> Res.string.timer_stop_at
            StepType.PreInfuse,
            StepType.Extract -> Res.string.timer_until
            else -> Res.string.timer_pour_to
        },
        formatNumber(it),
    )
}

/** What to do at [elapsedS], of a brew that ends at [targetG]. */
@Composable
internal fun CurrentStep(steps: List<TimerStep>, elapsedS: Double, targetG: Double?) {
    val index = steps.currentIndex(elapsedS).coerceAtLeast(0)
    val step = steps[index]
    TazzaCard(Modifier.fillMaxWidth(), raised = true) {
        Column(
            Modifier.fillMaxWidth().padding(TazzaTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
        ) {
            // Read out when the step changes, but not with every tick of the weight below.
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val goal = step.goal()
                if (goal != null) Muted(step.type.label())
                Text(
                    goal ?: step.type.label(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
            }
            val weight = steps.weightAt(elapsedS)
            if (weight != null && targetG != null) {
                LinearProgressIndicator(
                    progress = { (weight / targetG).toFloat() },
                    Modifier.fillMaxWidth().clearAndSetSemantics {},
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Muted(
                    stringResource(
                        Res.string.timer_scale,
                        weight.roundToInt(),
                        formatNumber(targetG),
                    )
                )
            }
            steps.getOrNull(index + 1)?.let {
                Muted(
                    stringResource(Res.string.timer_next, it.type.label(), formatDuration(it.atS))
                )
            }
        }
    }
}

/** All [steps], with a mark for those that are done at [elapsedS] and for the current one. */
@Composable
internal fun StepList(steps: List<TimerStep>, elapsedS: Double) {
    val current = steps.currentIndex(elapsedS)
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md)) {
        steps.forEachIndexed { index, step ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
            ) {
                StepMark(index, current)
                Column {
                    RowTitle(step.type.label())
                    Muted(
                        listOfNotNull(
                                formatDuration(step.atS),
                                step.toG?.let {
                                    stringResource(Res.string.bag_size, formatNumber(it))
                                },
                                step.note,
                            )
                            .joinToString(" \u00B7 ")
                    )
                }
            }
        }
    }
}

/** The number of a step, on the accent when it is the current one, or a check when it is done. */
@Composable
private fun StepMark(index: Int, current: Int) {
    val isDone = index < current
    val isNow = index == current
    val description =
        when {
            isDone -> stringResource(Res.string.timer_step_done)
            isNow -> stringResource(Res.string.timer_step_now)
            else -> null
        }
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.size(28.dp).clearAndSetSemantics {
            if (description != null) contentDescription = description
        },
        shape = CircleShape,
        color = if (isNow) colors.tertiary else colors.surfaceContainerHighest,
        contentColor = if (isNow) colors.onTertiary else colors.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                if (isDone) "\u2713" else "${index + 1}",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

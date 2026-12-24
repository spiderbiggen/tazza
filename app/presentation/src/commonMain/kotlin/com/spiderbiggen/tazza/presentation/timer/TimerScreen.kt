package com.spiderbiggen.tazza.presentation.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.BrewAccent
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TimerRing
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import com.spiderbiggen.tazza.presentation.brews.BrewPlan
import com.spiderbiggen.tazza.presentation.brews.formatDuration
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.label
import com.spiderbiggen.tazza.presentation.brews.toPlan
import com.spiderbiggen.tazza.presentation.components.BottomActionBar
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.mapping.toBrewAccent
import com.spiderbiggen.tazza.presentation.preview.sampleSetup
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_size
import com.spiderbiggen.tazza.presentation.resources.brew_grind
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.timer_log
import com.spiderbiggen.tazza.presentation.resources.timer_of
import com.spiderbiggen.tazza.presentation.resources.timer_pause
import com.spiderbiggen.tazza.presentation.resources.timer_reset
import com.spiderbiggen.tazza.presentation.resources.timer_resume
import com.spiderbiggen.tazza.presentation.resources.timer_start
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the timer is for. [timeS] is how long the recipe takes, if there is one. */
@Serializable
internal data class TimerSetup(
    val beanName: String,
    val methodName: String,
    val accent: BrewAccent,
    val plan: BrewPlan,
    val timeS: Double? = null,
    val steps: List<TimerStep> = emptyList(),
)

internal fun Recommendation.toTimerSetup() =
    TimerSetup(
        beanName = bag.bean.bean.name,
        methodName = method.name,
        accent = method.toBrewAccent(),
        plan = toPlan(),
        timeS = recipe?.timeS,
        steps = recipe?.steps.orEmpty().map { it.toTimerStep() },
    )

/** What the timer can ask for. */
internal class TimerActions(
    val onToggle: () -> Unit = {},
    val onReset: () -> Unit = {},
    val onLog: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The timer, connected to its [viewModel]. [onLog] gets the plan with the time it took. */
@Composable
internal fun TimerScreen(
    setup: TimerSetup,
    onBack: () -> Unit,
    onLog: (BrewPlan) -> Unit,
    viewModel: TimerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TimerScreen(
        setup,
        state,
        TimerActions(
            onToggle = viewModel::toggle,
            onReset = viewModel::reset,
            onLog = { onLog(setup.plan.copy(timeS = viewModel.finish())) },
            onBack = onBack,
        ),
    )
}

/** The timer for [setup] in the given [state]. The screen stays on while it is shown. */
@Composable
internal fun TimerScreen(
    setup: TimerSetup,
    state: TimerState,
    actions: TimerActions,
    modifier: Modifier = Modifier,
) {
    TazzaTheme(brewAccent = setup.accent) {
        TazzaScreen(
            title = { TimerTitle(setup) },
            modifier = modifier.keepScreenOn(),
            navigationIcon = {
                TazzaBackButton(actions.onBack, stringResource(Res.string.go_back))
            },
            bottomBar = { TimerControls(setup, state, actions) },
        ) { padding ->
            Column(
                Modifier.padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(TazzaTheme.spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
            ) {
                TimerRing(
                    progress = setup.timeS?.let { (state.elapsedS / it).toFloat() } ?: 0f,
                    time = formatElapsed(state.elapsedS),
                    caption =
                        setup.timeS?.let {
                            stringResource(Res.string.timer_of, formatDuration(it))
                        },
                )
                if (setup.steps.isNotEmpty()) {
                    CurrentStep(setup.steps, state.elapsedS, setup.plan.targetG)
                    StepList(setup.steps, state.elapsedS)
                }
            }
        }
    }
}

/** Whole seconds that have passed, unlike [formatDuration], which rounds. */
private fun formatElapsed(seconds: Double): String = formatDuration(seconds.toLong().toDouble())

@Composable
private fun TimerTitle(setup: TimerSetup) {
    Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(setup.beanName, style = MaterialTheme.typography.titleMedium)
        val plan = setup.plan
        Muted(
            listOfNotNull(
                    setup.methodName,
                    plan.doseG?.let { stringResource(Res.string.bag_size, formatNumber(it)) },
                    plan.grind?.let { stringResource(Res.string.brew_grind, it.label()) },
                )
                .joinToString(" \u00B7 ")
        )
    }
}

@Composable
private fun TimerControls(setup: TimerSetup, state: TimerState, actions: TimerActions) {
    val hasStarted = state.isRunning || state.elapsedS > 0
    val isPast = setup.timeS != null && state.elapsedS >= setup.timeS
    val size = Modifier.heightIn(min = 64.dp)
    BottomActionBar {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasStarted) {
                FilledTonalButton(actions.onReset, size) {
                    Text(stringResource(Res.string.timer_reset))
                }
            }
            val label =
                when {
                    state.isRunning -> Res.string.timer_pause
                    hasStarted -> Res.string.timer_resume
                    else -> Res.string.timer_start
                }
            if (hasStarted && !state.isRunning) {
                FilledTonalButton(actions.onToggle, size.weight(1f)) {
                    Text(stringResource(label))
                }
            } else {
                AccentButton(stringResource(label), actions.onToggle, size.weight(1f))
            }
        }
        if (hasStarted && (!state.isRunning || isPast)) {
            AccentButton(
                stringResource(Res.string.timer_log),
                actions.onLog,
                Modifier.padding(top = TazzaTheme.spacing.sm).then(size).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AccentButton(label: String, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick,
        modifier,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            ),
    ) {
        Text(label)
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun TimerRunningPreview() {
    TazzaTheme { TimerScreen(sampleSetup, TimerState(48.0, isRunning = true), TimerActions()) }
}

@PreviewLightDark
@Composable
private fun TimerPausedPreview() {
    TazzaTheme { TimerScreen(sampleSetup, TimerState(172.0), TimerActions()) }
}

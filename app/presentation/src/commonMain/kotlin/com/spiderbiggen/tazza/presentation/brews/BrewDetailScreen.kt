package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RatingStars
import com.spiderbiggen.tazza.design.components.TazzaEditButton
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.presentation.bags.label
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.Fact
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.Stat
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.bag_size
import com.spiderbiggen.tazza.presentation.resources.brew_temperature
import com.spiderbiggen.tazza.presentation.resources.brew_title
import com.spiderbiggen.tazza.presentation.resources.deleted_bag
import com.spiderbiggen.tazza.presentation.resources.deleted_brewer
import com.spiderbiggen.tazza.presentation.resources.deleted_grinder
import com.spiderbiggen.tazza.presentation.resources.deleted_method
import com.spiderbiggen.tazza.presentation.resources.edit_brew_title
import com.spiderbiggen.tazza.presentation.resources.home_dose
import com.spiderbiggen.tazza.presentation.resources.home_time
import com.spiderbiggen.tazza.presentation.resources.home_water
import com.spiderbiggen.tazza.presentation.resources.home_yield
import com.spiderbiggen.tazza.presentation.resources.label_bag
import com.spiderbiggen.tazza.presentation.resources.label_brewer
import com.spiderbiggen.tazza.presentation.resources.label_grind
import com.spiderbiggen.tazza.presentation.resources.label_grinder
import com.spiderbiggen.tazza.presentation.resources.label_method
import com.spiderbiggen.tazza.presentation.resources.label_notes
import com.spiderbiggen.tazza.presentation.resources.label_ratio
import com.spiderbiggen.tazza.presentation.resources.label_taste
import com.spiderbiggen.tazza.presentation.resources.label_taste_tags
import com.spiderbiggen.tazza.presentation.resources.label_temperature
import org.jetbrains.compose.resources.stringResource

/** What the screen of a brew can ask for. */
internal class BrewDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

/** One brew, connected to its [viewModel]. */
@Composable
internal fun BrewDetailScreen(
    viewModel: BrewDetailViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onLogin: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BrewDetailScreen(state, BrewDetailActions(onBack, onEdit, onLogin, viewModel::load))
}

/** One brew in the given [state]. */
@Composable
internal fun BrewDetailScreen(
    state: BrewDetailUiState,
    actions: BrewDetailActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = { ScreenTitle(Res.string.brew_title) },
        modifier = modifier,
        onBack = actions.onBack,
        actions = {
            if (state is BrewDetailUiState.Content) {
                TazzaEditButton(actions.onEdit, stringResource(Res.string.edit_brew_title))
            }
        },
    ) { padding ->
        when (state) {
            BrewDetailUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BrewDetailUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is BrewDetailUiState.Content ->
                FormColumn(padding) {
                    BrewHeading(state.brew, state.start.beanName)
                    BrewAmounts(state.brew)
                    BrewSetup(state.brew, state.start)
                    BrewResult(state.brew)
                }
        }
    }
}

@Composable
private fun BrewHeading(brew: Brew, beanName: String) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
        Text(
            beanName,
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Muted(brew.brewedAt.toDateText())
        brew.score?.let { RatingStars(it) }
    }
}

@Composable
private fun BrewAmounts(brew: Brew) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
    ) {
        Stat(grams(brew.doseG), stringResource(Res.string.home_dose))
        brew.yieldG?.let { Stat(grams(it), stringResource(Res.string.home_yield)) }
        brew.waterG?.let { Stat(grams(it), stringResource(Res.string.home_water)) }
        (brew.yieldG ?: brew.waterG)?.let {
            Stat(formatRatio(brew.doseG, it), stringResource(Res.string.label_ratio))
        }
        brew.timeText()?.let { Stat(it, stringResource(Res.string.home_time)) }
    }
}

@Composable
private fun grams(value: Double) = stringResource(Res.string.bag_size, formatNumber(value))

/** What it was made with. [start] has all that the [brew] refers to, also what was deleted. */
@Composable
private fun BrewSetup(brew: Brew, start: BrewStart) {
    val method = start.methods.find { it.method.id == brew.methodId } ?: return
    val deleted = start.deleted
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        Fact(
            stringResource(Res.string.label_method),
            if (deleted.method == null) method.method.name
            else stringResource(Res.string.deleted_method),
        )
        method.brewers
            .find { it.brewer.id == brew.brewerId }
            ?.let {
                Fact(
                    stringResource(Res.string.label_brewer),
                    if (deleted.brewer == null) it.name
                    else stringResource(Res.string.deleted_brewer),
                )
            }
        method.grinders
            .find { it.id == brew.grinderId }
            ?.let {
                Fact(
                    stringResource(Res.string.label_grinder),
                    if (deleted.grinder == null) it.name
                    else stringResource(Res.string.deleted_grinder),
                )
            }
        Fact(stringResource(Res.string.label_grind), brew.grind.label())
        brew.waterTempC?.let {
            Fact(
                stringResource(Res.string.label_temperature),
                stringResource(Res.string.brew_temperature, formatNumber(it)),
            )
        }
        start.bags
            .find { it.id == brew.bagId }
            ?.let {
                Fact(
                    stringResource(Res.string.label_bag),
                    if (deleted.bag == null) it.label() else stringResource(Res.string.deleted_bag),
                )
            }
    }
}

/** How it tasted, as far as the user said. */
@Composable
private fun BrewResult(brew: Brew) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm)) {
        brew.rating?.let { Fact(stringResource(Res.string.label_taste), it.label()) }
        if (brew.tasteTags.isNotEmpty()) {
            Fact(stringResource(Res.string.label_taste_tags), brew.tasteTags.joinToString(", "))
        }
        brew.notes?.let { Fact(stringResource(Res.string.label_notes), it) }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BrewDetailPreview() {
    val brew = fullBrew.copy(tasteTags = listOf("Lemon", "Cocoa"), notes = "A bit too fast.")
    TazzaTheme {
        BrewDetailScreen(BrewDetailUiState.Content(brew, sampleStart), BrewDetailActions())
    }
}

package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.BeanThumb
import com.spiderbiggen.tazza.design.components.RoastMeter
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaTag
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.brews.brewHistory
import com.spiderbiggen.tazza.presentation.components.BottomActionBar
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.label_flavour
import com.spiderbiggen.tazza.presentation.resources.label_process
import com.spiderbiggen.tazza.presentation.resources.label_variety
import com.spiderbiggen.tazza.presentation.resources.log_brew
import com.spiderbiggen.tazza.presentation.resources.retry
import com.spiderbiggen.tazza.presentation.resources.roast_description
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * One bean's facts and the user's brews of it, connected to its [viewModel]. "Log brew" calls
 * [onLogBrew], or [onLoginToLogBrew] when the user has to log in first. [onLogin] is for a login
 * that the server no longer accepts.
 */
@Composable
internal fun BeanDetailScreen(
    viewModel: BeanDetailViewModel,
    onBack: () -> Unit,
    onLogBrew: () -> Unit,
    onLoginToLogBrew: () -> Unit,
    onLogin: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brews by viewModel.brews.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) { viewModel.loadBrews() }
    BeanDetailScreen(
        state = state,
        brews = brews,
        actions =
            BeanDetailActions(
                onBack = onBack,
                onRetry = viewModel::retry,
                onLogBrew = {
                    scope.launch {
                        if (viewModel.isLoggedIn()) onLogBrew() else onLoginToLogBrew()
                    }
                },
                onRetryBrews = viewModel::loadBrews,
                onLogin = onLogin,
            ),
    )
}

/** What the bean detail screen can ask for. */
internal class BeanDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLogBrew: () -> Unit = {},
    val onRetryBrews: () -> Unit = {},
    val onLogin: () -> Unit = {},
)

/** One bean's facts and [brews] in the given [state]. */
@Composable
internal fun BeanDetailScreen(
    state: BeanDetailUiState,
    brews: BrewsUiState,
    actions: BeanDetailActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            (state as? BeanDetailUiState.Content)?.detail?.roasterName?.let { RoasterTitle(it) }
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
        bottomBar = { if (state is BeanDetailUiState.Content) LogBrewBar(actions.onLogBrew) },
    ) { padding ->
        when (state) {
            BeanDetailUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BeanDetailUiState.Error -> {
                val gone = state.message == ErrorMessage.BeanNotFound
                ErrorState(
                    message = state.message,
                    actionLabel =
                        stringResource(if (gone) Res.string.go_back else Res.string.retry),
                    onAction = if (gone) actions.onBack else actions.onRetry,
                    modifier = Modifier.padding(padding),
                )
            }
            is BeanDetailUiState.Content ->
                LazyColumn(
                    Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(TazzaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
                ) {
                    item(key = "facts") { BeanFacts(state.detail) }
                    brewHistory(brews, actions.onRetryBrews, actions.onLogin)
                }
        }
    }
}

@Composable
private fun LogBrewBar(onClick: () -> Unit) {
    BottomActionBar {
        Button(onClick, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.log_brew)) }
    }
}

@Composable
private fun RoasterTitle(name: String) {
    Text(
        name.uppercase(),
        // Some screen readers spell out capitals, so give them the plain name.
        Modifier.semantics { contentDescription = name },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun BeanFacts(detail: BeanDetail, modifier: Modifier = Modifier) {
    val bean = detail.bean
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg)) {
            BeanThumb(roast = bean.roastLevel?.toRoastShade(), size = 72.dp)
            Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
                Text(
                    bean.name,
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                bean.originText()?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                bean.roastLevel?.let { LabelledRoast(it) }
            }
        }
        if (bean.flavorNotes.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
            ) {
                bean.flavorNotes.forEach { TazzaTag(it) }
            }
        }
        bean.process?.let { Fact(stringResource(Res.string.label_process), it) }
        bean.variety?.let { Fact(stringResource(Res.string.label_variety), it) }
        if (detail.flavorTagNames.isNotEmpty()) {
            Fact(stringResource(Res.string.label_flavour), detail.flavorTagNames.joinToString(", "))
        }
    }
}

@Composable
private fun LabelledRoast(roast: RoastLevel) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoastMeter(
            roast = roast.toRoastShade(),
            contentDescription = stringResource(Res.string.roast_description, roast.label()),
        )
        // The meter's description already says this.
        Text(
            roast.label(),
            Modifier.clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
    ) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(2f))
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BeanDetailPreview() {
    val brews = BrewsUiState.Content(persistentListOf(fullBrew, minimalBrew))
    TazzaTheme {
        BeanDetailScreen(BeanDetailUiState.Content(completeDetail), brews, BeanDetailActions())
    }
}

@PreviewLightDark
@Composable
private fun BeanDetailNameOnlyPreview() {
    val detail = BeanDetail(nameOnlyBean, roasterName = null, flavorTagNames = emptyList())
    val brews = BrewsUiState.Error(ErrorMessage.Unavailable)
    TazzaTheme { BeanDetailScreen(BeanDetailUiState.Content(detail), brews, BeanDetailActions()) }
}

@PreviewLightDark
@Composable
private fun BeanDetailNotFoundPreview() {
    val state = BeanDetailUiState.Error(ErrorMessage.BeanNotFound)
    TazzaTheme { BeanDetailScreen(state, BrewsUiState.LoggedOut, BeanDetailActions()) }
}

package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.label_flavour
import com.spiderbiggen.tazza.presentation.resources.label_process
import com.spiderbiggen.tazza.presentation.resources.label_variety
import com.spiderbiggen.tazza.presentation.resources.retry
import com.spiderbiggen.tazza.presentation.resources.roast_description
import org.jetbrains.compose.resources.stringResource

/** One bean's facts, connected to its [viewModel]. */
@Composable
internal fun BeanDetailScreen(viewModel: BeanDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BeanDetailScreen(state = state, onBack = onBack, onRetry = viewModel::retry)
}

/** One bean's facts in the given [state]. */
@Composable
internal fun BeanDetailScreen(
    state: BeanDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            (state as? BeanDetailUiState.Content)?.detail?.roasterName?.let { RoasterTitle(it) }
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(onBack, stringResource(Res.string.go_back)) },
    ) { padding ->
        when (state) {
            BeanDetailUiState.Loading -> LoadingState(Modifier.padding(padding))
            is BeanDetailUiState.Error -> {
                val gone = state.message == ErrorMessage.BeanNotFound
                ErrorState(
                    message = state.message,
                    actionLabel =
                        stringResource(if (gone) Res.string.go_back else Res.string.retry),
                    onAction = if (gone) onBack else onRetry,
                    modifier = Modifier.padding(padding),
                )
            }
            is BeanDetailUiState.Content ->
                BeanFacts(
                    state.detail,
                    Modifier.fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(padding)
                        .padding(TazzaTheme.spacing.lg),
                )
        }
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
    TazzaTheme { BeanDetailScreen(BeanDetailUiState.Content(completeDetail), {}, {}) }
}

@PreviewLightDark
@Composable
private fun BeanDetailNameOnlyPreview() {
    val detail = BeanDetail(nameOnlyBean, roasterName = null, flavorTagNames = emptyList())
    TazzaTheme { BeanDetailScreen(BeanDetailUiState.Content(detail), {}, {}) }
}

@PreviewLightDark
@Composable
private fun BeanDetailNotFoundPreview() {
    TazzaTheme { BeanDetailScreen(BeanDetailUiState.Error(ErrorMessage.BeanNotFound), {}, {}) }
}

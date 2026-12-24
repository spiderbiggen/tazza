package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.Gear
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowDivider
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.preview.sampleGear
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_brewer
import com.spiderbiggen.tazza.presentation.resources.add_grinder
import com.spiderbiggen.tazza.presentation.resources.brewers_empty
import com.spiderbiggen.tazza.presentation.resources.brewers_title
import com.spiderbiggen.tazza.presentation.resources.gear_logged_out
import com.spiderbiggen.tazza.presentation.resources.gear_title
import com.spiderbiggen.tazza.presentation.resources.grind_settings
import com.spiderbiggen.tazza.presentation.resources.grinders_empty
import com.spiderbiggen.tazza.presentation.resources.grinders_title
import com.spiderbiggen.tazza.presentation.resources.log_in
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the Gear screen can ask for. [onOpen] gets the id of what was tapped. */
internal class GearActions(
    val onAdd: (GearKind) -> Unit = {},
    val onOpen: (GearKind, String) -> Unit = { _, _ -> },
    val onSettings: (UserGrinderId) -> Unit = {},
    val onLogin: () -> Unit = {},
)

/** The user's grinders and brewers, connected to their [viewModel]. */
@Composable
internal fun GearScreen(actions: GearActions, viewModel: GearViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GearScreen(state, actions, onRetry = viewModel::load)
}

/** The user's grinders and brewers in the given [state]. */
@Composable
internal fun GearScreen(
    state: GearUiState,
    actions: GearActions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = { ScreenTitle(Res.string.gear_title) },
        modifier = modifier,
    ) { padding ->
        when (state) {
            GearUiState.Loading -> LoadingState(Modifier.padding(padding))
            GearUiState.LoggedOut ->
                MessageState(
                    stringResource(Res.string.gear_logged_out),
                    Modifier.padding(padding),
                ) {
                    Button(actions.onLogin) { Text(stringResource(Res.string.log_in)) }
                }
            is GearUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(onRetry, actions.onLogin, onBack = {}),
                    Modifier.padding(padding),
                )
            is GearUiState.Content -> GearList(state.gear, actions, Modifier.padding(padding))
        }
    }
}

/** A row of the list. Only a grinder has [onSettings]. */
private class GearRow(
    val id: String,
    val name: String,
    val onSettings: (() -> Unit)? = null,
    val facts: @Composable () -> List<String>,
)

@Composable
private fun GearList(gear: Gear, actions: GearActions, modifier: Modifier = Modifier) {
    val grinders =
        gear.grinders.map {
            val id = it.grinder.id
            GearRow(id.value, it.name, { actions.onSettings(id) }) { it.facts() }
        }
    val brewers = gear.brewers.map { GearRow(it.brewer.id.value, it.name) { it.facts() } }
    LazyColumn(modifier.fillMaxSize()) {
        section(
            GearKind.Grinder,
            Res.string.grinders_title,
            Res.string.grinders_empty,
            grinders,
            actions,
        )
        section(
            GearKind.Brewer,
            Res.string.brewers_title,
            Res.string.brewers_empty,
            brewers,
            actions,
        )
    }
}

private fun LazyListScope.section(
    kind: GearKind,
    title: StringResource,
    empty: StringResource,
    rows: List<GearRow>,
    actions: GearActions,
) {
    item(key = "$kind title") {
        Text(
            stringResource(title),
            Modifier.padding(horizontal = TazzaTheme.spacing.lg)
                .padding(top = TazzaTheme.spacing.lg)
                .semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
    }
    if (rows.isEmpty()) {
        item(key = "$kind empty") {
            Muted(stringResource(empty), Modifier.padding(TazzaTheme.spacing.lg))
        }
    }
    itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
        if (index > 0) RowDivider()
        Column(
            Modifier.fillMaxWidth()
                .clickable { actions.onOpen(kind, row.id) }
                .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
        ) {
            RowTitle(row.name)
            row.facts().forEach { Muted(it) }
        }
        row.onSettings?.let { onSettings ->
            val label = stringResource(Res.string.grind_settings)
            TextButton(
                onSettings,
                Modifier.padding(horizontal = TazzaTheme.spacing.xs).semantics {
                    contentDescription = "$label, ${row.name}"
                },
            ) {
                Text(label)
            }
        }
    }
    item(key = "$kind add") {
        TextButton({ actions.onAdd(kind) }, Modifier.padding(horizontal = TazzaTheme.spacing.xs)) {
            Text(
                stringResource(
                    when (kind) {
                        GearKind.Grinder -> Res.string.add_grinder
                        GearKind.Brewer -> Res.string.add_brewer
                    }
                )
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GearPreview() {
    TazzaTheme { GearScreen(GearUiState.Content(sampleGear), GearActions(), {}) }
}

@PreviewLightDark
@Composable
private fun GearEmptyPreview() {
    val state = GearUiState.Content(Gear(emptyList(), emptyList()))
    TazzaTheme { GearScreen(state, GearActions(), {}) }
}

@PreviewLightDark
@Composable
private fun GearLoggedOutPreview() {
    TazzaTheme { GearScreen(GearUiState.LoggedOut, GearActions(), {}) }
}

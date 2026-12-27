package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RatingStars
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brews_empty
import com.spiderbiggen.tazza.presentation.resources.brews_title
import com.spiderbiggen.tazza.presentation.resources.loading
import com.spiderbiggen.tazza.presentation.resources.open_brew
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import org.jetbrains.compose.resources.stringResource

/** What the brew section of a bean shows. */
internal sealed interface BrewsUiState {
    /** Brews are personal, so there is nothing to show without a login. */
    data object LoggedOut : BrewsUiState

    data object Loading : BrewsUiState

    /**
     * The user's [brews] of the bean, newest first, which may be empty, and the [nudge] for the
     * next espresso if there is one. [methodNames] may miss some.
     */
    data class Content(
        val brews: ImmutableList<Brew>,
        val nudge: GrindNudge? = null,
        val methodNames: ImmutableMap<MethodId, String> = persistentMapOf(),
    ) : BrewsUiState

    data class Error(val message: ErrorMessage) : BrewsUiState
}

/** These brews as they are shown. */
internal fun BeanBrews.toUiState() =
    BrewsUiState.Content(brews.toImmutableList(), nudge, methodNames.toImmutableMap())

/**
 * The brew section as items of a list that also shows the bean. A brew that is tapped is opened.
 */
internal fun LazyListScope.brewHistory(
    state: BrewsUiState,
    errorActions: ErrorActions,
    onOpen: (Brew) -> Unit,
) {
    if (state == BrewsUiState.LoggedOut) return
    (state as? BrewsUiState.Content)?.nudge?.let { nudge ->
        item(key = "nudge") { GrindNudgeCard(nudge) }
    }
    item(key = "brews-title") {
        Text(
            stringResource(Res.string.brews_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
    }
    when (state) {
        BrewsUiState.LoggedOut -> Unit
        BrewsUiState.Loading ->
            item(key = "brews-loading") {
                val description = stringResource(Res.string.loading)
                CircularProgressIndicator(Modifier.semantics { contentDescription = description })
            }
        is BrewsUiState.Error ->
            item(key = "brews-error") { BrewsError(state.message, errorActions) }
        is BrewsUiState.Content ->
            if (state.brews.isEmpty()) {
                item(key = "brews-empty") {
                    Text(
                        stringResource(Res.string.brews_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.brews, key = { it.id.value }) {
                    BrewCard(it, state.methodNames[it.methodId]) { onOpen(it) }
                }
            }
    }
}

@Composable
private fun BrewsError(message: ErrorMessage, actions: ErrorActions) {
    val (label, onAction) = actions.forMessage(message)
    Column {
        ErrorText(message)
        TextButton(onAction) { Text(label) }
    }
}

@Composable
private fun BrewCard(brew: Brew, methodName: String?, onClick: () -> Unit) {
    val open = stringResource(Res.string.open_brew)
    TazzaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.clickable(onClickLabel = open, role = Role.Button, onClick = onClick)
                .padding(TazzaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
        ) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
            ) {
                Text(brew.brewedAt.toDateText(), style = MaterialTheme.typography.titleMedium)
                brew.score?.let { RatingStars(it) }
            }
            Text(
                brew.summary(methodName),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

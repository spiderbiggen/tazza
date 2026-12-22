package com.spiderbiggen.tazza.presentation.brews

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.RatingStars
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brews_empty
import com.spiderbiggen.tazza.presentation.resources.brews_title
import com.spiderbiggen.tazza.presentation.resources.loading
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.retry
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

/** What the brew section of a bean shows. */
internal sealed interface BrewsUiState {
    /** Brews are personal, so there is nothing to show without a login. */
    data object LoggedOut : BrewsUiState

    data object Loading : BrewsUiState

    /** The user's [brews] of the bean, newest first, which may be empty. */
    data class Content(val brews: ImmutableList<Brew>) : BrewsUiState

    data class Error(val message: ErrorMessage) : BrewsUiState
}

/** The brew section as items of a list that also shows the bean. */
internal fun LazyListScope.brewHistory(
    state: BrewsUiState,
    onRetry: () -> Unit,
    onLogin: () -> Unit,
) {
    if (state == BrewsUiState.LoggedOut) return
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
            item(key = "brews-error") { BrewsError(state.message, onRetry, onLogin) }
        is BrewsUiState.Content ->
            if (state.brews.isEmpty()) {
                item(key = "brews-empty") {
                    Text(
                        stringResource(Res.string.brews_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.brews, key = { it.id.value }) { BrewCard(it) }
            }
    }
}

@Composable
private fun BrewsError(message: ErrorMessage, onRetry: () -> Unit, onLogin: () -> Unit) {
    val needsLogin = message == ErrorMessage.LoginExpired
    Column {
        ErrorText(message)
        TextButton(onClick = if (needsLogin) onLogin else onRetry) {
            Text(stringResource(if (needsLogin) Res.string.log_in else Res.string.retry))
        }
    }
}

@Composable
private fun BrewCard(brew: Brew) {
    TazzaCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(
            Modifier.padding(TazzaTheme.spacing.md),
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
                brew.summary(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

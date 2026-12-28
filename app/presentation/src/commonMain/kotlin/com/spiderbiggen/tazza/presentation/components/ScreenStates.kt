package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.loading
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.retry
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** How long a screen may be empty before it says that it is loading. */
internal val LoadingIndicatorDelay = 300.milliseconds

/** Centred [LoadingIndicator] for a first load. */
@Composable
internal fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
}

/**
 * Progress indicator that only appears after [LoadingIndicatorDelay]. Reading what is on the device
 * takes less than that, so an indicator would only flash.
 */
@Composable
internal fun LoadingIndicator() {
    var isLate by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LoadingIndicatorDelay)
        isLate = true
    }
    if (isLate) {
        val description = stringResource(Res.string.loading)
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

/** Centred [text] with an optional [action] below it. */
@Composable
internal fun MessageState(
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Column(
        modifier.fillMaxSize().padding(TazzaTheme.spacing.xl),
        verticalArrangement =
            Arrangement.spacedBy(TazzaTheme.spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        action()
    }
}

/** A button to log in, when that helps with [error]. */
@Composable
internal fun LoginButton(error: ErrorMessage, onLogin: () -> Unit) {
    if (error == ErrorMessage.LoginExpired) {
        TextButton(onLogin) { Text(stringResource(Res.string.log_in)) }
    }
}

/** The text for this message. */
@Composable internal fun ErrorMessage.text(): String = stringResource(resource)

/** What the user can do about an error, see [forMessage]. */
internal class ErrorActions(
    private val onRetry: () -> Unit,
    private val onLogin: () -> Unit,
    private val onBack: () -> Unit,
) {
    /** Label and callback of the one action that helps with [message]. */
    @Composable
    fun forMessage(message: ErrorMessage): Pair<String, () -> Unit> =
        when (message) {
            ErrorMessage.LoginExpired -> stringResource(Res.string.log_in) to onLogin
            ErrorMessage.BeanNotFound,
            ErrorMessage.BagNotFound,
            ErrorMessage.BrewNotFound,
            ErrorMessage.RecipeNotFound,
            ErrorMessage.MethodNotFound,
            ErrorMessage.GearNotFound,
            ErrorMessage.NotInCatalog,
            ErrorMessage.UsedByOthers,
            ErrorMessage.InUse -> stringResource(Res.string.go_back) to onBack
            ErrorMessage.Unavailable,
            ErrorMessage.WrongCredentials,
            ErrorMessage.TooManyAttempts,
            ErrorMessage.PhotoUnusable,
            ErrorMessage.NotAShop,
            ErrorMessage.ShopUnavailable,
            ErrorMessage.ShopReadAgain,
            ErrorMessage.FileNotSaved,
            ErrorMessage.Unknown -> stringResource(Res.string.retry) to onRetry
        }
}

/** Centred error [message] with the button from [actions] that helps with it. */
@Composable
internal fun ErrorState(
    message: ErrorMessage,
    actions: ErrorActions,
    modifier: Modifier = Modifier,
) {
    val (label, onAction) = actions.forMessage(message)
    ErrorState(message, label, onAction, modifier)
}

/** Centred error [message] with one button. */
@Composable
internal fun ErrorState(
    message: ErrorMessage,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MessageState(message.text(), modifier) {
        Button(onClick = onAction) { Text(actionLabel) }
    }
}

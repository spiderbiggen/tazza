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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.error_bag_not_found
import com.spiderbiggen.tazza.presentation.resources.error_bean_not_found
import com.spiderbiggen.tazza.presentation.resources.error_gear_not_found
import com.spiderbiggen.tazza.presentation.resources.error_in_use
import com.spiderbiggen.tazza.presentation.resources.error_login_expired
import com.spiderbiggen.tazza.presentation.resources.error_not_in_catalog
import com.spiderbiggen.tazza.presentation.resources.error_photo_unusable
import com.spiderbiggen.tazza.presentation.resources.error_unavailable
import com.spiderbiggen.tazza.presentation.resources.error_unknown
import com.spiderbiggen.tazza.presentation.resources.error_used_by_others
import com.spiderbiggen.tazza.presentation.resources.error_wrong_credentials
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.loading
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.retry
import org.jetbrains.compose.resources.stringResource

/** Centred progress indicator for a first load. */
@Composable
internal fun LoadingState(modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.loading)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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

/** The text for this message. */
@Composable
internal fun ErrorMessage.text(): String =
    stringResource(
        when (this) {
            ErrorMessage.Unavailable -> Res.string.error_unavailable
            ErrorMessage.BeanNotFound -> Res.string.error_bean_not_found
            ErrorMessage.BagNotFound -> Res.string.error_bag_not_found
            ErrorMessage.GearNotFound -> Res.string.error_gear_not_found
            ErrorMessage.NotInCatalog -> Res.string.error_not_in_catalog
            ErrorMessage.UsedByOthers -> Res.string.error_used_by_others
            ErrorMessage.InUse -> Res.string.error_in_use
            ErrorMessage.LoginExpired -> Res.string.error_login_expired
            ErrorMessage.WrongCredentials -> Res.string.error_wrong_credentials
            ErrorMessage.PhotoUnusable -> Res.string.error_photo_unusable
            ErrorMessage.Unknown -> Res.string.error_unknown
        }
    )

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
            ErrorMessage.GearNotFound,
            ErrorMessage.NotInCatalog,
            ErrorMessage.UsedByOthers,
            ErrorMessage.InUse -> stringResource(Res.string.go_back) to onBack
            ErrorMessage.Unavailable,
            ErrorMessage.WrongCredentials,
            ErrorMessage.PhotoUnusable,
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

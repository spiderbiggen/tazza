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
import com.spiderbiggen.tazza.presentation.resources.error_bean_not_found
import com.spiderbiggen.tazza.presentation.resources.error_unavailable
import com.spiderbiggen.tazza.presentation.resources.error_unknown
import com.spiderbiggen.tazza.presentation.resources.loading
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

/** Centred error [message] with one button. */
@Composable
internal fun ErrorState(
    message: ErrorMessage,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text =
        when (message) {
            ErrorMessage.Unavailable -> Res.string.error_unavailable
            ErrorMessage.BeanNotFound -> Res.string.error_bean_not_found
            ErrorMessage.Unknown -> Res.string.error_unknown
        }
    MessageState(stringResource(text), modifier) {
        Button(onClick = onAction) { Text(actionLabel) }
    }
}

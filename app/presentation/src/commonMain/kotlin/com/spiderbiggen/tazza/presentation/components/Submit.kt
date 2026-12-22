package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.loading
import org.jetbrains.compose.resources.stringResource

/** Full-width button that sends a form. It shows progress in place of its label. */
@Composable
internal fun SubmitButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    inProgress: Boolean,
    modifier: Modifier = Modifier,
) {
    Button(onClick, modifier.fillMaxWidth(), enabled = enabled) {
        if (inProgress) {
            val description = stringResource(Res.string.loading)
            CircularProgressIndicator(
                Modifier.size(20.dp).semantics { contentDescription = description },
                strokeWidth = 2.dp,
            )
        } else {
            Text(label)
        }
    }
}

/** Error [message] next to what caused it. Screen readers announce it when it appears. */
@Composable
internal fun ErrorText(message: ErrorMessage, modifier: Modifier = Modifier) {
    Text(
        message.text(),
        modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

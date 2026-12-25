package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.cancel
import com.spiderbiggen.tazza.presentation.resources.delete
import org.jetbrains.compose.resources.stringResource

/** Deletes something after the user confirms it, see [DeleteDialog]. */
@Composable
internal fun DeleteButton(
    label: String,
    question: String,
    consequence: String,
    enabled: Boolean,
    onDelete: () -> Unit,
) {
    var asks by rememberSaveable { mutableStateOf(false) }
    if (asks) DeleteDialog(question, consequence, onDelete, onDismiss = { asks = false })
    OutlinedButton(
        onClick = { asks = true },
        Modifier.fillMaxWidth(),
        enabled = enabled,
        colors =
            ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        Text(label)
    }
}

/** Asks to confirm deleting something, with what follows from it. */
@Composable
internal fun DeleteDialog(
    question: String,
    consequence: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(question) },
        text = { Text(consequence) },
        confirmButton = {
            TextButton({
                onDismiss()
                onDelete()
            }) {
                Text(stringResource(Res.string.delete))
            }
        },
        dismissButton = {
            TextButton(onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

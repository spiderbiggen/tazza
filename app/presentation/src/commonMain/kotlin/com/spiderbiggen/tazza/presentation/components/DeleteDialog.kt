package com.spiderbiggen.tazza.presentation.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.cancel
import com.spiderbiggen.tazza.presentation.resources.delete
import org.jetbrains.compose.resources.stringResource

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

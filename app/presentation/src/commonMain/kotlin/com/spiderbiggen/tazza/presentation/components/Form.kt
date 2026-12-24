package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.save
import org.jetbrains.compose.resources.stringResource

/** The scrolling fields of a form, inside the [padding] of its screen. */
@Composable
internal fun FormColumn(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        // Outside the scroll, so a focused field never ends up behind the save bar.
        Modifier.fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(TazzaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        content = content,
    )
}

/** A [label] above [content] that has none of its own. */
@Composable
internal fun Labelled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** Whether a form can be saved, is being saved, or why that failed. */
internal data class SaveStatus(
    val canSave: Boolean,
    val isSaving: Boolean,
    val error: ErrorMessage?,
)

/**
 * The save button of a form. After a failure it says why, that [notSaved], and offers a login when
 * that helps.
 */
@Composable
internal fun SaveBar(
    status: SaveStatus,
    notSaved: String,
    onSave: () -> Unit,
    onLogin: () -> Unit,
    label: String = stringResource(Res.string.save),
) {
    BottomActionBar {
        status.error?.let { error ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ErrorText(error)
                    Text(
                        notSaved,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (error == ErrorMessage.LoginExpired) {
                    TextButton(onLogin) { Text(stringResource(Res.string.log_in)) }
                }
            }
        }
        SubmitButton(
            label = label,
            onClick = onSave,
            enabled = status.canSave,
            inProgress = status.isSaving,
        )
    }
}

/** Puts [shown] in the field. A field that has that text keeps its cursor. */
internal fun TextFieldState.show(shown: String) {
    if (!text.contentEquals(shown)) setTextAndPlaceCursorAtEnd(shown)
}

package com.spiderbiggen.tazza.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.RefreshStatus
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.retry
import com.spiderbiggen.tazza.presentation.toErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

/** What the user can choose from in a form, which loads separately from the form itself. */
internal sealed interface Choices<out T> {
    data object Loading : Choices<Nothing>

    data class Loaded<T>(val items: ImmutableList<T>) : Choices<T>

    data class Failed(val message: ErrorMessage) : Choices<Nothing>
}

/**
 * These rows as choices, or why there are none. They are loading until they are all there, and what
 * there is can be chosen from when the rest does not come.
 */
internal fun <T> Stored<List<T>>?.toChoices(refresh: RefreshStatus): Choices<T> {
    val rows = this?.map { all -> all.takeIf { isComplete || it.isNotEmpty() } }
    return rows
        .toShow(refresh, showsPart = true)
        ?.fold({ Choices.Failed(it.toErrorMessage()) }, { Choices.Loaded(it.toImmutableList()) })
        ?: Choices.Loading
}

/** Says that choices could not be loaded, in the place where they would be. */
@Composable
internal fun ChoicesError(message: ErrorMessage, onRetry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ErrorText(message, Modifier.weight(1f))
        TextButton(onRetry) { Text(stringResource(Res.string.retry)) }
    }
}

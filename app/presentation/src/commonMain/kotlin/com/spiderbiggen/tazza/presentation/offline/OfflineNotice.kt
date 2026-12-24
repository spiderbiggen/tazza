package com.spiderbiggen.tazza.presentation.offline

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.offline_ok
import com.spiderbiggen.tazza.presentation.resources.offline_refused
import com.spiderbiggen.tazza.presentation.resources.offline_waiting
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What became of the edits that were made without the server. */
internal class OfflineNoticeViewModel(private val offline: OfflineEditsRepository) : ViewModel() {
    val edits: StateFlow<OfflineEdits> = offline.edits

    fun forgetRefused() {
        viewModelScope.launch { offline.forgetRefused() }
    }
}

@Composable
internal fun OfflineNotice(viewModel: OfflineNoticeViewModel = koinViewModel()) {
    val edits by viewModel.edits.collectAsStateWithLifecycle()
    OfflineNotice(edits, onForgetRefused = viewModel::forgetRefused)
}

/** Says how many edits wait or were refused. It takes no room when there are none. */
@Composable
internal fun OfflineNotice(
    edits: OfflineEdits,
    onForgetRefused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (edits == OfflineEdits()) return
    Surface(
        modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(horizontal = TazzaTheme.spacing.lg)) {
            if (edits.waiting > 0) {
                Text(
                    pluralStringResource(
                        Res.plurals.offline_waiting,
                        edits.waiting,
                        edits.waiting,
                    ),
                    Modifier.padding(vertical = TazzaTheme.spacing.sm),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (edits.refused > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pluralStringResource(
                            Res.plurals.offline_refused,
                            edits.refused,
                            edits.refused,
                        ),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onForgetRefused) { Text(stringResource(Res.string.offline_ok)) }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun OfflineNoticePreview() {
    TazzaTheme { OfflineNotice(OfflineEdits(waiting = 2, refused = 1), onForgetRefused = {}) }
}

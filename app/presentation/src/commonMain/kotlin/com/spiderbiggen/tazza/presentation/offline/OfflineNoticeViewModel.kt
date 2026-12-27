package com.spiderbiggen.tazza.presentation.offline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What became of the edits that were made without the server. */
internal class OfflineNoticeViewModel(private val offline: OfflineEditsRepository) : ViewModel() {
    val edits: StateFlow<OfflineEdits> = offline.edits

    fun forgetRefused() {
        viewModelScope.launch { offline.forgetRefused() }
    }
}

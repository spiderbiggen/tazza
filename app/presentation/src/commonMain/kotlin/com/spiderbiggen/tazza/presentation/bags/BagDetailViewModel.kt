package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BagDetail
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBagDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** What the screen of a bag shows. */
internal sealed interface BagDetailUiState {
    data object Loading : BagDetailUiState

    data class Error(val message: ErrorMessage) : BagDetailUiState

    /** The bag, with the status it has [today]. [changeError] is why it could not be changed. */
    data class Content(
        val detail: BagDetail,
        val today: LocalDate,
        val canChange: Boolean = true,
        val changeError: ErrorMessage? = null,
    ) : BagDetailUiState
}

/**
 * Shows the bag with this [id] as it is on the device, asks the server for newer data each time
 * [state] is collected again, and changes the bag.
 */
internal class BagDetailViewModel(
    id: BagId,
    observeBagDetail: ObserveBagDetail,
    refresher: Refresher,
    private val bags: BagRepository,
    private val mapState: MapBagDetailUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val detail: StateFlow<Stored<BagDetail?>?> =
        observeBagDetail(id).stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveBagDetail.parts) }

    /** How far the last change is. It is idle again once the bag is stored. */
    private val change = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<BagDetailUiState> =
        stateFrom(detail, refresh.status, change, onShown = ::load, current = ::current)

    private fun current() =
        mapState(detail.value.toShow(refresh.status.value), currentDay(), change.value)

    /** Asks the server for newer data. What is already shown stays until that is there. */
    fun load() {
        if (change.value is SendStatus.Failed) change.value = SendStatus.Idle
        refresh.start()
    }

    /** Marks the bag as finished today, or as open when it is finished. */
    fun toggleFinished() {
        val content = current() as? BagDetailUiState.Content
        val bag = content?.takeIf { it.canChange }?.detail?.bag ?: return
        change.value = SendStatus.Sending
        val changed = bag.copy(finishedOn = if (bag.isFinished) null else currentDay())
        viewModelScope.launch {
            change.value =
                bags
                    .saveBag(changed)
                    .fold(
                        {
                            SendStatus.Failed(it.toPersonalErrorMessage(ErrorMessage.BagNotFound))
                        },
                        { SendStatus.Idle },
                    )
        }
    }
}

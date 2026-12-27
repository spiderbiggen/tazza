package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BagDetail
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.usecases.GetBagDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.Job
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

/** Loads the bag with this [id] each time [state] is collected again, and changes it. */
internal class BagDetailViewModel(
    private val id: BagId,
    private val getBagDetail: GetBagDetail,
    private val bags: BagRepository,
    private val mapState: MapBagDetailUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, BagDetail>?>(null)

    /** How far the last change is. It is idle again once the changed bag is shown. */
    private val change = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<BagDetailUiState> =
        stateFrom(loaded, change, onShown = ::load) {
            mapState(loaded.value, currentDay(), change.value)
        }

    private var loading: Job? = null

    /** Loads the bag. What is already shown stays until the new data is there. */
    fun load() {
        if (change.value == SendStatus.Sending) return
        if (loaded.value?.isLeft() == true) loaded.value = null
        loading?.cancel()
        loading = viewModelScope.launch {
            loaded.value = getBagDetail(id)
            change.value = SendStatus.Idle
        }
    }

    /** Marks the bag as finished today, or as open when it is finished. */
    fun toggleFinished() {
        val detail = loaded.value?.getOrNull() ?: return
        if (!change.value.allowsEdit()) return
        // One that is still running has the bag as it was.
        loading?.cancel()
        change.value = SendStatus.Sending
        val bag = detail.bag
        val changed = bag.copy(finishedOn = if (bag.isFinished) null else currentDay())
        viewModelScope.launch {
            change.value =
                bags
                    .saveBag(changed)
                    .onRight { loaded.value = detail.copy(bag = changed).right() }
                    .fold(
                        {
                            SendStatus.Failed(it.toPersonalErrorMessage(ErrorMessage.BagNotFound))
                        },
                        { SendStatus.Idle },
                    )
        }
    }
}

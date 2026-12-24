package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.usecases.BagDetail
import com.spiderbiggen.tazza.domain.usecases.GetBagDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
        val isChanging: Boolean = false,
        val changeError: ErrorMessage? = null,
        val isDeleted: Boolean = false,
    ) : BagDetailUiState {
        val canChange: Boolean
            get() = !isChanging && !isDeleted
    }
}

/**
 * Loads the bag with this [id] each time [state] is collected again, also after a quick return, and
 * changes it.
 */
internal class BagDetailViewModel(
    private val id: BagId,
    private val getBagDetail: GetBagDetail,
    private val bags: BagRepository,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BagDetailUiState>(BagDetailUiState.Loading)
    val state: StateFlow<BagDetailUiState> =
        mutableState
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(),
                BagDetailUiState.Loading,
            )

    private var loading: Job? = null

    /** Loads the bag. What is already shown stays until the new data is there. */
    fun load() {
        val content = mutableState.value as? BagDetailUiState.Content
        if (content?.canChange == false) return
        if (content == null) mutableState.value = BagDetailUiState.Loading
        loading?.cancel()
        loading = viewModelScope.launch {
            mutableState.value =
                getBagDetail(id)
                    .fold(
                        {
                            BagDetailUiState.Error(
                                it.toPersonalErrorMessage(ErrorMessage.BagNotFound)
                            )
                        },
                        { BagDetailUiState.Content(it, currentDay()) },
                    )
        }
    }

    /** Marks the bag as finished today, or as open when it is finished. */
    fun toggleFinished() = change { bag ->
        val changed = bag.copy(finishedOn = if (bag.isFinished) null else currentDay())
        bags.saveBag(changed).map { { it.copy(detail = it.detail.copy(bag = changed)) } }
    }

    fun delete() = change { bag -> bags.deleteBag(bag.id).map { { it.copy(isDeleted = true) } } }

    /** Sends a change of the bag. [send] gives what to change on the screen once it is stored. */
    private fun change(
        send:
            suspend (Bag) -> Either<
                    DomainError,
                    (BagDetailUiState.Content) -> BagDetailUiState.Content,
                >
    ) {
        val content = mutableState.value as? BagDetailUiState.Content ?: return
        if (!content.canChange) return
        // One that is still running has the bag as it was.
        loading?.cancel()
        mutableState.value = content.copy(isChanging = true, changeError = null)
        viewModelScope.launch {
            val result = send(content.detail.bag)
            mutableState.update { current ->
                if (current !is BagDetailUiState.Content) return@update current
                val done = current.copy(isChanging = false)
                result.fold(
                    {
                        done.copy(changeError = it.toPersonalErrorMessage(ErrorMessage.BagNotFound))
                    },
                    { onStored -> onStored(done) },
                )
            }
        }
    }
}

package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the bean detail screen shows. */
internal sealed interface BeanDetailUiState {
    data object Loading : BeanDetailUiState

    data class Content(val detail: BeanDetail) : BeanDetailUiState

    data class Error(val message: ErrorMessage) : BeanDetailUiState
}

/** Loads the bean with this [id] once when created. */
internal class BeanDetailViewModel(
    private val id: BeanId,
    private val getBeanDetail: GetBeanDetail,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BeanDetailUiState>(BeanDetailUiState.Loading)
    val state: StateFlow<BeanDetailUiState> = mutableState.asStateFlow()

    private var loading: Job? = null

    init {
        load()
    }

    /** Loads the bean again, unless a load is still running. */
    fun retry() = load()

    private fun load() {
        if (loading?.isActive == true) return
        mutableState.value = BeanDetailUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                getBeanDetail(id)
                    .fold(
                        { BeanDetailUiState.Error(it.toDetailMessage()) },
                        { BeanDetailUiState.Content(it) },
                    )
        }
    }
}

private fun DomainError.toDetailMessage() =
    if (this == DomainError.NotFound) ErrorMessage.BeanNotFound else toErrorMessage()

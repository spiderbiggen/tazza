package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.navigation.MethodFormKey
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the form for an own method shows. [isLoaded] is false until the values of an existing one
 * are there, and [loadError] is why they are not.
 */
internal data class MethodFormUiState(
    val isNew: Boolean,
    val isLoaded: Boolean = isNew,
    val loadError: ErrorMessage? = null,
    val category: MethodCategory? = null,
    val status: SendStatus = SendStatus.Idle,
) {
    val canEdit: Boolean
        get() = isLoaded && (status is SendStatus.Failed || status == SendStatus.Idle)
}

/** The form for the user's own brew method that the [key] tells about. */
internal class MethodFormViewModel(
    private val key: MethodFormKey,
    private val methods: MethodRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val mutableState =
        MutableStateFlow(
            MethodFormUiState(
                key.isNew,
                // What the user entered survives the system ending the app.
                isLoaded = key.isNew || savedState.contains(NAME),
                category = savedState.get<String>(CATEGORY)?.let(MethodCategory::valueOf),
            )
        )
    val state: StateFlow<MethodFormUiState> = mutableState.asStateFlow()

    /** What is in the text field. */
    val name = TextFieldState(savedState.get<String>(NAME).orEmpty())

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        viewModelScope.launch {
            snapshotFlow { name.text.toString() }
                .collect { if (state.value.isLoaded) savedState[NAME] = it }
        }
    }

    /** Loads the values of an existing method, unless they were there before. */
    fun load() {
        if (state.value.isLoaded) return
        mutableState.update { it.copy(loadError = null) }
        viewModelScope.launch {
            methods.getOwnMethods().fold(::showLoadError) { own ->
                val method = own.find { it.id.value == key.id }
                if (method == null) showLoadError(DomainError.NotFound) else show(method)
            }
        }
    }

    private fun showLoadError(error: DomainError) = mutableState.update {
        it.copy(loadError = error.toMessage())
    }

    private fun show(method: Method) {
        name.show(method.name)
        savedState[NAME] = method.name
        mutableState.update { it.copy(isLoaded = true) }
        choose(method.category)
    }

    fun choose(category: MethodCategory) {
        if (!state.value.canEdit) return
        savedState[CATEGORY] = category.name
        mutableState.update { it.copy(category = category) }
    }

    /** Stores the method, unless something is missing. */
    fun save() {
        val category = state.value.category
        val typed = name.text.trim().toString()
        if (category != null && typed.isNotEmpty()) {
            send { methods.saveMethod(Method(MethodId(key.id), typed, category)) }
        }
    }

    /** Deletes the stored method. */
    fun delete() {
        if (!key.isNew) send { methods.deleteMethod(MethodId(key.id)) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        if (!state.value.canEdit) return
        mutableState.update { it.copy(status = SendStatus.Sending) }
        viewModelScope.launch {
            val status = request().fold({ SendStatus.Failed(it.toMessage()) }, { SendStatus.Done })
            mutableState.update { it.copy(status = status) }
        }
    }

    private fun onLogin() {
        if (state.value.loadError == ErrorMessage.LoginExpired) load()
        mutableState.update {
            val isExpired = it.status == SendStatus.Failed(ErrorMessage.LoginExpired)
            if (isExpired) it.copy(status = SendStatus.Idle) else it
        }
    }

    private companion object {
        const val NAME = "name"
        const val CATEGORY = "category"
    }
}

private fun DomainError.toMessage() = toPersonalErrorMessage(ErrorMessage.MethodNotFound)

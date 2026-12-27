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
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.navigation.MethodFormKey
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val canEdit: Boolean = isLoaded,
)

/** The form for the user's own brew method that the [key] tells about. */
internal class MethodFormViewModel(
    private val key: MethodFormKey,
    private val methods: MethodRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapMethodFormUiState,
) : ViewModel() {
    // What the user entered survives the system ending the app.
    private val isLoaded = MutableStateFlow(key.isNew || savedState.contains(NAME))
    private val loadError = MutableStateFlow<ErrorMessage?>(null)
    private val category =
        MutableStateFlow(savedState.get<String>(CATEGORY)?.let(MethodCategory::valueOf))
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<MethodFormUiState> =
        stateFrom(isLoaded, loadError, category, status, current = ::current)

    /** What is in the text field. */
    val name = TextFieldState(savedState.get<String>(NAME).orEmpty())

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        viewModelScope.launch {
            snapshotFlow { name.text.toString() }
                .collect { if (isLoaded.value) savedState[NAME] = it }
        }
    }

    private fun current() =
        mapState(key.isNew, isLoaded.value, loadError.value, category.value, status.value)

    /** Loads the values of an existing method, unless they were there before. */
    fun load() {
        if (isLoaded.value) return
        loadError.value = null
        viewModelScope.launch {
            methods.getOwnMethods().fold(::showLoadError) { own ->
                val method = own.find { it.id == key.id }
                if (method == null) showLoadError(DomainError.NotFound) else show(method)
            }
        }
    }

    private fun showLoadError(error: DomainError) {
        loadError.value = error.toMessage()
    }

    private fun show(method: Method) {
        name.show(method.name)
        savedState[NAME] = method.name
        isLoaded.value = true
        choose(method.category)
    }

    fun choose(chosen: MethodCategory) {
        if (!current().canEdit) return
        savedState[CATEGORY] = chosen.name
        category.value = chosen
    }

    /** Stores the method, unless something is missing. */
    fun save() {
        val category = category.value
        val typed = name.text.trim().toString()
        if (category != null && typed.isNotEmpty()) {
            send { methods.saveMethod(Method(key.id, typed, category)) }
        }
    }

    /** Deletes the stored method. */
    fun delete() {
        if (!key.isNew) send { methods.deleteMethod(key.id) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        if (!current().canEdit) return
        status.value = SendStatus.Sending
        viewModelScope.launch {
            status.value =
                request().fold({ SendStatus.Failed(it.toMessage()) }, { SendStatus.Done })
        }
    }

    private fun onLogin() {
        if (loadError.value == ErrorMessage.LoginExpired) load()
        status.update { it.afterLogin() }
    }

    private companion object {
        const val NAME = "name"
        const val CATEGORY = "category"
    }
}

private fun DomainError.toMessage() = toPersonalErrorMessage(ErrorMessage.MethodNotFound)

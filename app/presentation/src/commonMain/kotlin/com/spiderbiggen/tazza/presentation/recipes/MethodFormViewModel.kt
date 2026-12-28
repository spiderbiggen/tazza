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
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormTexts
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.StoredForm
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.navigation.MethodFormKey
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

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

/** What the user entered. [isStarted] is true once the values of an existing one are there. */
@Serializable
internal data class MethodForm(
    val name: String = "",
    val category: MethodCategory? = null,
    val isStarted: Boolean = false,
)

/** The form for the user's own brew method that the [key] tells about. */
internal class MethodFormViewModel(
    private val key: MethodFormKey,
    private val methods: MethodRepository,
    private val auth: AuthRepository,
    refresher: Refresher,
    savedState: SavedStateHandle,
    private val mapState: MapMethodFormUiState,
) : ViewModel() {
    private val stored = MutableStateFlow<Stored<MethodForm?>?>(null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(setOf(DataPart.Methods)) }
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)

    /** What is in the text field. */
    val name = TextFieldState()
    private val texts =
        object : FormTexts<MethodForm> {
            override fun copyInto(form: MethodForm) = form.copy(name = name.text.toString())

            override fun show(form: MethodForm) = name.show(form.name)
        }
    private val entered =
        StoredForm(EnteredValues(savedState, MethodForm.serializer()), texts, MethodForm())
    val state: StateFlow<MethodFormUiState> =
        stateFrom(
            entered.form,
            stored,
            refresh.status,
            status,
            onShown = ::load,
            current = ::current,
        )

    init {
        if (!key.isNew) {
            follow(methods.ownMethods().map(::ownMethod), status) {
                it.value?.let(entered::follow)
                stored.value = it
            }
        }
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        viewModelScope.launch {
            snapshotFlow { name.text.toString() }
                .collect { if (current().canEdit) entered.keep(entered.current()) }
        }
    }

    private fun current() = mapState(key.isNew, entered.form.value, loadError(), status.value)

    /** Why the values of an existing method are not there. */
    private fun loadError(): ErrorMessage? =
        stored.value.toShow(refresh.status.value)?.leftOrNull()?.toMessage()

    private fun ownMethod(own: Stored<List<Method>>): Stored<MethodForm?> = own.map { all ->
        all.find { it.id == key.id }?.let { MethodForm(it.name, it.category, isStarted = true) }
    }

    /** Asks the server for newer values. A form that was changed keeps what the user entered. */
    fun load() {
        if (!key.isNew) refresh.start()
    }

    fun choose(chosen: MethodCategory) {
        if (current().canEdit) entered.keep(entered.current().copy(category = chosen))
    }

    /** Stores the method, unless something is missing. */
    fun save() {
        val form = entered.current()
        val category = form.category
        val typed = form.name.trim()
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
        if (current().loadError == ErrorMessage.LoginExpired) refresh.restart()
        status.update { it.afterLogin() }
    }
}

private fun DomainError.toMessage() = toPersonalErrorMessage(ErrorMessage.MethodNotFound)

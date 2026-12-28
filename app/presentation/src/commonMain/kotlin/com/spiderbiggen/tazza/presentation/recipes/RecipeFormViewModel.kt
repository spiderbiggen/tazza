package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveRecipeBook
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.isLoginRejected
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.RecipeFormKey
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the recipe form shows. */
internal sealed interface RecipeFormUiState {
    data object Loading : RecipeFormUiState

    data class Error(val message: ErrorMessage) : RecipeFormUiState

    /** The [form] of a recipe that [isNew] or exists, and [status] of what was sent. */
    data class Content(
        val form: RecipeForm,
        val isNew: Boolean,
        val status: SendStatus = SendStatus.Idle,
        val canEdit: Boolean = true,
    ) : RecipeFormUiState
}

/** The form for the user's own recipe that the [key] tells about. */
internal class RecipeFormViewModel(
    private val key: RecipeFormKey,
    observeBook: ObserveRecipeBook,
    refresher: Refresher,
    private val recipes: RecipeRepository,
    private val auth: AuthRepository,
    savedState: SavedStateHandle,
    private val mapState: MapRecipeFormUiState,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val form = MutableStateFlow<Stored<RecipeForm?>?>(null)
    private val entered = EnteredValues(savedState, RecipeInput.serializer())
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveRecipeBook.parts) }
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<RecipeFormUiState> =
        stateFrom(form, refresh.status, status, onShown = ::load) {
            val shown = form.value.toShow(refresh.status.value.during(status.value))
            mapState(key.isNew, shown, status.value)
        }

    private var keeping: Job? = null

    init {
        follow(observeBook(), status, ::show)
        viewModelScope.launch { auth.logins.collect { onLogin() } }
    }

    /** Asks the server for newer data. A form that was changed keeps what the user entered. */
    fun load() = refresh.start()

    private fun show(book: Stored<RecipeBook>) {
        // Without the rest, a choice of the recipe could seem to be gone.
        if (book.isComplete) form.value = Stored(formFor(book.value), isComplete = true)
        else if (form.value?.value == null) form.value = Stored(null, isComplete = false)
    }

    /** The form with what the [book] has now, or null when the recipe is gone. */
    private fun formFor(book: RecipeBook): RecipeForm? {
        val shown = form.value?.value
        val start = book.startInput()?.let { RecipeForm(book, it) }
        return when {
            start != null && entered.isUntouched(shown?.input ?: entered.kept) ->
                // As the fields give it, or it would look like a change.
                if (shown?.input == start.input) shown.also { it.book = book }
                else start.also { entered.startFrom(it.input) }.also(::keep)
            shown != null -> shown.also { it.book = book }
            else -> entered.kept?.let { RecipeForm(book, it) }?.also(::keep)
        }
    }

    /** Stores the recipe, unless something in it is missing or wrong. */
    fun save() {
        val form = form.value?.value ?: return
        val recipe = form.input.toRecipe(key.id, form.book, now())
        if (recipe != null) send { recipes.saveRecipe(recipe) }
    }

    /** Deletes the stored recipe. */
    fun delete() {
        if (!key.isNew && form.value?.value != null) send { recipes.deleteRecipe(key.id) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        if (!status.value.allowsEdit()) return
        status.value = SendStatus.Sending
        viewModelScope.launch {
            status.value =
                request()
                    .fold(
                        {
                            val message = it.toPersonalErrorMessage(ErrorMessage.RecipeNotFound)
                            SendStatus.Failed(message)
                        },
                        { SendStatus.Done },
                    )
        }
    }

    /** What the form starts with, or null when the recipe is gone. */
    private fun RecipeBook.startInput(): RecipeInput? {
        val source = recipes.find { it.id == (key.copyOf ?: key.id) }
        return when {
            source != null -> source.toInput().copy(isPublic = !key.isNew && source.isPublic)
            key.isNew && key.copyOf == null ->
                RecipeInput(methodId = key.methodId ?: methods.firstOrNull()?.id)
            else -> null
        }
    }

    /** What is typed in the [form] survives the system ending the app. */
    private fun keep(form: RecipeForm) {
        keeping?.cancel()
        keeping = viewModelScope.launch {
            snapshotFlow { form.input }.collect(entered::keep)
        }
    }

    private fun onLogin() {
        if (refresh.status.value.isLoginRejected) refresh.restart()
        status.update { it.afterLogin() }
    }
}

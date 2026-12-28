package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.usecases.GetRecipeBook
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.RecipeFormKey
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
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
    private val getBook: GetRecipeBook,
    private val recipes: RecipeRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapRecipeFormUiState,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, RecipeForm>?>(null)
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<RecipeFormUiState> =
        stateFrom(loaded, status) { mapState(key.isNew, loaded.value, status.value) }

    private var keeping: Job? = null

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
    }

    fun load() {
        loaded.value = null
        viewModelScope.launch {
            loaded.value =
                getBook().flatMap { book ->
                    val input = storedInput() ?: book.startInput()
                    input?.let { kept(book, it).right() } ?: DomainError.NotFound.left()
                }
        }
    }

    /** Stores the recipe, unless something in it is missing or wrong. */
    fun save() {
        val form = loaded.value?.getOrNull() ?: return
        val recipe = form.input.toRecipe(key.id, form.book, now())
        if (recipe != null) send { recipes.saveRecipe(recipe) }
    }

    /** Deletes the stored recipe. */
    fun delete() {
        if (!key.isNew && loaded.value?.isRight() == true) send { recipes.deleteRecipe(key.id) }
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

    /** The form with this [input]. What is typed in it survives the system ending the app. */
    private fun kept(book: RecipeBook, input: RecipeInput): RecipeForm {
        val form = RecipeForm(book, input)
        keeping?.cancel()
        keeping = viewModelScope.launch {
            snapshotFlow { form.input }.collect { savedState.store(INPUT, it) }
        }
        return form
    }

    private fun storedInput(): RecipeInput? = savedState.load(INPUT)

    private fun onLogin() {
        if (loaded.value?.leftOrNull() == DomainError.Unauthorized) load()
        status.update { it.afterLogin() }
    }

    private companion object {
        const val INPUT = "input"
    }
}

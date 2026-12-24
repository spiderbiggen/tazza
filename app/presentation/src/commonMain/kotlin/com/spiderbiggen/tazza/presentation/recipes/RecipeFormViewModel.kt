package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import com.spiderbiggen.tazza.domain.usecases.GetRecipeBook
import com.spiderbiggen.tazza.domain.usecases.RecipeBook
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.SaveStatus
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.RecipeFormKey
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    ) : RecipeFormUiState {
        val canEdit: Boolean
            get() = status is SendStatus.Failed || status == SendStatus.Idle
    }
}

/** How far storing or deleting something is. */
internal sealed interface SendStatus {
    data object Idle : SendStatus

    data object Sending : SendStatus

    data object Done : SendStatus

    data class Failed(val message: ErrorMessage) : SendStatus

    /** What is left of it after a login, which solves [ErrorMessage.LoginExpired]. */
    fun afterLogin(): SendStatus = if (this == Failed(ErrorMessage.LoginExpired)) Idle else this

    /** The same for the save button of a form that [canSave] or not. */
    fun toSaveStatus(canSave: Boolean) =
        SaveStatus(canSave, this == Sending, (this as? Failed)?.message)
}

/** The form for the user's own recipe that the [key] tells about. */
internal class RecipeFormViewModel(
    private val key: RecipeFormKey,
    private val getBook: GetRecipeBook,
    private val recipes: RecipeRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val mutableState = MutableStateFlow<RecipeFormUiState>(RecipeFormUiState.Loading)
    val state: StateFlow<RecipeFormUiState> = mutableState.asStateFlow()

    private var keeping: Job? = null

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
    }

    fun load() {
        mutableState.value = RecipeFormUiState.Loading
        viewModelScope.launch {
            mutableState.value =
                getBook().fold({ RecipeFormUiState.Error(it.toMessage()) }) { book ->
                    when (val input = storedInput() ?: book.startInput()) {
                        null -> RecipeFormUiState.Error(ErrorMessage.RecipeNotFound)
                        else -> RecipeFormUiState.Content(kept(book, input), key.isNew)
                    }
                }
        }
    }

    /** Stores the recipe, unless something in it is missing or wrong. */
    fun save() {
        val content = mutableState.value as? RecipeFormUiState.Content ?: return
        val recipe = content.form.input.toRecipe(key.id, content.form.book, now())
        if (recipe != null) send(content) { recipes.saveRecipe(recipe) }
    }

    /** Deletes the stored recipe. */
    fun delete() {
        val content = mutableState.value as? RecipeFormUiState.Content ?: return
        if (!key.isNew) send(content) { recipes.deleteRecipe(RecipeId(key.id)) }
    }

    private fun send(
        content: RecipeFormUiState.Content,
        request: suspend () -> Either<DomainError, Unit>,
    ) {
        if (!content.canEdit) return
        mutableState.value = content.copy(status = SendStatus.Sending)
        viewModelScope.launch {
            val status = request().fold({ SendStatus.Failed(it.toMessage()) }, { SendStatus.Done })
            mutableState.value = content.copy(status = status)
        }
    }

    /** What the form starts with, or null when the recipe is gone. */
    private fun RecipeBook.startInput(): RecipeInput? {
        val source = recipes.find { it.id.value == (key.copyOf ?: key.id) }
        return when {
            source != null -> source.toInput().copy(isPublic = !key.isNew && source.isPublic)
            key.isNew && key.copyOf == null ->
                RecipeInput(methodId = key.methodId ?: methods.firstOrNull()?.id?.value)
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
        val current = mutableState.value
        if (current == RecipeFormUiState.Error(ErrorMessage.LoginExpired)) load()
        if (current is RecipeFormUiState.Content) {
            mutableState.value = current.copy(status = current.status.afterLogin())
        }
    }

    private companion object {
        const val INPUT = "input"
    }
}

private fun DomainError.toMessage() = toPersonalErrorMessage(ErrorMessage.RecipeNotFound)

package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.newId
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
import kotlinx.serialization.json.Json

/** What the bag form shows. */
internal sealed interface BagFormUiState {
    data object Loading : BagFormUiState

    data class Error(val message: ErrorMessage) : BagFormUiState

    /** The [form] for a bag of [bean], or to correct the [stored] one. */
    data class Content(
        val bean: BeanDetail,
        val stored: Bag?,
        val today: LocalDate,
        val form: BagForm,
        val isSaving: Boolean = false,
        val saveError: ErrorMessage? = null,
        val isSaved: Boolean = false,
    ) : BagFormUiState {
        /** False from the moment the bag is sent, so what is stored is what the user sees. */
        val canEdit: Boolean
            get() = !isSaving && !isSaved

        val canSave: Boolean
            get() = canEdit && form.canSave
    }
}

/** The fields of the form that are typed in. */
internal class BagFormTexts {
    val otherSize = TextFieldState()
    val price = TextFieldState()
    val notes = TextFieldState()

    fun show(form: BagForm) {
        otherSize.show(form.otherSize)
        price.show(form.price)
        notes.show(form.notes)
    }

    /** The [form] with what is typed now. */
    fun copyTo(form: BagForm): BagForm =
        form.copy(
            otherSize = otherSize.text.toString(),
            price = price.text.toString(),
            notes = notes.text.toString(),
        )
}

/** The form for a new bag of the bean with this [beanId], or to correct the one with [bagId]. */
internal class BagFormViewModel(
    private val beanId: BeanId,
    private val bagId: BagId?,
    private val getBeanDetail: GetBeanDetail,
    private val bags: BagRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BagFormUiState>(BagFormUiState.Loading)

    /**
     * Loads when the screen starts collecting, to repeat a load that failed for lack of a login.
     */
    val state: StateFlow<BagFormUiState> =
        mutableState
            .onStart { load() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), BagFormUiState.Loading)

    /** What the user types. Typing in it changes the form in [state]. */
    val texts = BagFormTexts()

    private var loading: Job? = null

    init {
        viewModelScope.launch { auth.logins.collect { clearLoginError() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyTo(BagForm()) }.collect { copyText() }
        }
    }

    /** Loads the bean, and the bag to correct, unless they are there or on their way. */
    fun load() {
        if (loading?.isActive == true || mutableState.value is BagFormUiState.Content) return
        mutableState.value = BagFormUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                loadContent()
                    .fold(
                        {
                            val missing =
                                if (bagId == null) ErrorMessage.BeanNotFound
                                else ErrorMessage.BagNotFound
                            BagFormUiState.Error(it.toPersonalErrorMessage(missing))
                        },
                        { it },
                    )
        }
    }

    private suspend fun loadContent(): Either<DomainError, BagFormUiState.Content> = either {
        val stored = bagId?.let { id ->
            ensureNotNull(bags.getBags(beanId).bind().find { it.id == id }) {
                DomainError.NotFound
            }
        }
        val bean = getBeanDetail(beanId).bind()
        val form = storedForm().startedFrom(stored, ::newId)
        savedState[FORM] = Json.encodeToString(form)
        texts.show(form)
        BagFormUiState.Content(bean, stored, currentDay(), form)
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (BagForm) -> BagForm) {
        val content = mutableState.value as? BagFormUiState.Content
        if (content?.canEdit != true) return
        val form = change(texts.copyTo(content.form))
        savedState[FORM] = Json.encodeToString(form)
        texts.show(form)
        updateContent { it.copy(form = form) }
    }

    /** Stores the bag. */
    fun save() {
        copyText()
        val content =
            (mutableState.value as? BagFormUiState.Content)?.takeIf { it.canSave } ?: return
        val bag = content.form.toBag(beanId, content.stored) ?: return
        updateContent { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result = bags.saveBag(bag)
            updateContent { current ->
                result
                    .fold(
                        { current.copy(saveError = it.toPersonalErrorMessage()) },
                        { current.copy(isSaved = true) },
                    )
                    .copy(isSaving = false)
            }
        }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyText() {
        val content = mutableState.value as? BagFormUiState.Content ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }

    private fun clearLoginError() = updateContent {
        if (it.saveError == ErrorMessage.LoginExpired) it.copy(saveError = null) else it
    }

    private fun storedForm(): BagForm =
        savedState.get<String>(FORM)?.let { Json.decodeFromString(it) } ?: BagForm()

    private fun updateContent(change: (BagFormUiState.Content) -> BagFormUiState.Content) =
        mutableState.update {
            if (it is BagFormUiState.Content) change(it) else it
        }

    private companion object {
        const val FORM = "form"
    }
}

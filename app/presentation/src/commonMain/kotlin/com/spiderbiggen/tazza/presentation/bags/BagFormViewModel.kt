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
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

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
        /** False from the moment the bag is sent, so what is stored is what the user sees. */
        val canEdit: Boolean = true,
        val canSave: Boolean = false,
        val isSaving: Boolean = false,
        val saveError: ErrorMessage? = null,
        /** Whether the bag is stored or deleted. */
        val isDone: Boolean = false,
        val isDeleted: Boolean = false,
    ) : BagFormUiState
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
    private val mapState: MapBagFormUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, LoadedBag>?>(null)
    private val form = MutableStateFlow(BagForm())
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)

    /**
     * Loads when the screen starts collecting, to repeat a load that failed for lack of a login.
     */
    val state: StateFlow<BagFormUiState> =
        stateFrom(loaded, form, status, onShown = ::load, current = ::current)

    /** What the user types. Typing in it changes the form in [state]. */
    val texts = BagFormTexts()

    private var loading: Job? = null

    init {
        viewModelScope.launch { auth.logins.collect { status.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyTo(BagForm()) }.collect { copyText() }
        }
    }

    private fun current() =
        mapState(isNew = bagId == null, loaded.value, form.value, currentDay(), status.value)

    /** Loads the bean, and the bag to correct, unless they are there or on their way. */
    fun load() {
        if (loading?.isActive == true || loaded.value?.isRight() == true) return
        loaded.value = null
        loading = viewModelScope.launch { loaded.value = loadContent() }
    }

    private suspend fun loadContent(): Either<DomainError, LoadedBag> = either {
        val stored = bagId?.let { id ->
            ensureNotNull(bags.getBags(beanId).bind().find { it.id == id }) {
                DomainError.NotFound
            }
        }
        val bean = getBeanDetail(beanId).bind()
        keep(storedForm().startedFrom(stored, ::newId))
        LoadedBag(bean, stored)
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (BagForm) -> BagForm) {
        val content = current() as? BagFormUiState.Content
        if (content?.canEdit == true) keep(change(texts.copyTo(content.form)))
    }

    /** Stores the bag. */
    fun save() {
        copyText()
        val content = (current() as? BagFormUiState.Content)?.takeIf { it.canSave } ?: return
        val bag = content.form.toBag(beanId, content.stored) ?: return
        send { bags.saveBag(bag) }
    }

    /** Deletes the bag that is corrected. */
    fun delete() {
        val content = current() as? BagFormUiState.Content
        val id = content?.takeIf { it.canEdit }?.stored?.id
        if (id != null) send(SendStatus.Deleted) { bags.deleteBag(id) }
    }

    private fun send(
        success: SendStatus = SendStatus.Done,
        request: suspend () -> Either<DomainError, Unit>,
    ) {
        status.value = SendStatus.Sending
        viewModelScope.launch {
            status.value =
                request()
                    .fold(
                        {
                            SendStatus.Failed(it.toPersonalErrorMessage(ErrorMessage.BagNotFound))
                        },
                        { success },
                    )
        }
    }

    private fun keep(changed: BagForm) {
        savedState.store(FORM, changed)
        texts.show(changed)
        form.value = changed
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyText() {
        val content = current() as? BagFormUiState.Content ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }

    private fun storedForm(): BagForm = savedState.load(FORM) ?: BagForm()

    private companion object {
        const val FORM = "form"
    }
}

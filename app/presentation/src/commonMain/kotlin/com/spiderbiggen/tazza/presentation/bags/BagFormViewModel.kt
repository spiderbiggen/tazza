package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBeanDetail
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormTexts
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.StoredForm
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.refreshWithBean
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
internal class BagFormTexts : FormTexts<BagForm> {
    val otherSize = TextFieldState()
    val price = TextFieldState()
    val notes = TextFieldState()

    override fun show(form: BagForm) {
        otherSize.show(form.otherSize)
        price.show(form.price)
        notes.show(form.notes)
    }

    /** The [form] with what is typed now. */
    override fun copyInto(form: BagForm): BagForm =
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
    observeBeanDetail: ObserveBeanDetail,
    refresher: Refresher,
    private val bags: BagRepository,
    private val auth: AuthRepository,
    savedState: SavedStateHandle,
    private val mapState: MapBagFormUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val loaded = MutableStateFlow<Stored<LoadedBag?>?>(null)
    private val refresh =
        Refresh(viewModelScope) {
            val own = if (bagId == null) emptySet() else setOf(DataPart.Bags)
            refresher.refreshWithBean(beanId, ObserveBeanDetail.parts + own)
        }

    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)

    /** What the user types. Typing in it changes the form in [state]. */
    val texts = BagFormTexts()
    private val entered =
        StoredForm(EnteredValues(savedState, BagForm.serializer()), texts, BagForm())

    val state: StateFlow<BagFormUiState> =
        stateFrom(
            loaded,
            entered.form,
            refresh.status,
            status,
            onShown = ::load,
            current = ::current,
        )

    init {
        follow(combine(observeBeanDetail(beanId), bags.bags(beanId), ::loadedBag), status) {
            // Newer values go in the form before the screen shows it.
            if (it.isComplete) it.value?.let(::start)
            loaded.value = it
        }
        viewModelScope.launch { auth.logins.collect { status.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(BagForm()) }.collect { copyText() }
        }
    }

    private fun current() =
        mapState(
            isNew = bagId == null,
            loaded.value.toShow(refresh.status.value.during(status.value)),
            entered.form.value,
            currentDay(),
            status.value,
        )

    /** Asks the server for newer data. A form that was changed keeps what the user entered. */
    fun load() = refresh.start()

    private fun loadedBag(bean: Stored<BeanDetail?>, own: Stored<List<Bag>>): Stored<LoadedBag?> {
        val stored = own.value.find { it.id == bagId }
        val loaded = bean.value?.let { LoadedBag(it, stored) }
        return if (bagId == null) Stored(loaded, bean.isComplete)
        else Stored(loaded.takeIf { stored != null }, bean.isComplete && own.isComplete)
    }

    private fun start(loaded: LoadedBag) {
        val id = entered.form.value.id
        entered.follow(BagForm().startedFrom(loaded.stored) { id ?: newId() })
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (BagForm) -> BagForm) {
        val content = current() as? BagFormUiState.Content
        if (content?.canEdit == true) entered.keep(change(entered.current()))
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

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyText() {
        val content = current() as? BagFormUiState.Content ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }
}

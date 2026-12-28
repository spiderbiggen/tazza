package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.StoredForm
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import com.spiderbiggen.tazza.presentation.photos.PhotoUploader
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toCatalogErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the bean form shows. [loadError] is why the values of an existing bean are not there.
 * [savedBean] is set once the bean is stored. [isUnknownBarcode] is true for a new bean whose bag
 * was scanned. [origins] are only suggestions, so they are empty when they could not be loaded.
 */
internal data class BeanFormUiState(
    val form: BeanForm = BeanForm(),
    val roasters: Choices<Roaster> = Choices.Loading,
    val flavorTags: Choices<FlavorTag> = Choices.Loading,
    val origins: ImmutableList<Origin> = persistentListOf(),
    val isNew: Boolean = true,
    /** False while the values of an existing bean are not there. */
    val hasForm: Boolean = true,
    /** False from the moment the bean is sent, so what is stored is what the user sees. */
    val canEdit: Boolean = true,
    val canSave: Boolean = false,
    val loadError: ErrorMessage? = null,
    val isSending: Boolean = false,
    val sendError: ErrorMessage? = null,
    val savedBean: BeanId? = null,
    val isDeleted: Boolean = false,
    val photo: PhotoStatus = PhotoStatus.Idle,
    val isUnknownBarcode: Boolean = false,
)

/** Where the bean form gets what there is to choose from. */
internal class BeanChoices(
    val roasters: RoasterRepository,
    val flavorTags: FlavorTagRepository,
    val origins: OriginRepository,
    val refresher: Refresher,
)

/**
 * The form for a bean in the shared catalog, new or existing as the [key] says, with a new roaster
 * if needed.
 */
internal class BeanFormViewModel(
    private val key: BeanFormKey,
    private val store: BeanStore,
    private val choices: BeanChoices,
    private val auth: AuthRepository,
    savedState: SavedStateHandle,
    private val mapState: MapBeanFormUiState,
    private val newIds: () -> NewBeanIds = {
        NewBeanIds(key.id ?: BeanId(newId()), RoasterId(newId()))
    },
) : ViewModel() {
    private val id = key.id
    private val progress = MutableStateFlow(FormProgress())
    private val stored = MutableStateFlow<Stored<BeanForm?>?>(null)
    private val refresh = Refresh(viewModelScope) { id?.let { store.refresh(it) }.orEmpty() }
    private val roasters = Suggested(choices.roasters.roasters(), DataPart.Roasters)
    private val flavorTags = Suggested(choices.flavorTags.flavorTags(), DataPart.FlavorTags)
    private val origins = Suggested(choices.origins.origins(), DataPart.Origins)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = BeanFormTexts()
    private val entered =
        StoredForm(
            EnteredValues(savedState, BeanForm.serializer()),
            texts,
            BeanForm(name = key.name.orEmpty(), barcode = key.barcode.orEmpty()),
        )
    val state: StateFlow<BeanFormUiState> =
        stateFrom(
            entered.form,
            progress,
            stored,
            refresh.status,
            roasters.changes,
            flavorTags.changes,
            origins.changes,
            onShown = ::onShown,
            current = ::current,
        )

    /** Uploads a photo and puts it in the form. */
    val photos =
        PhotoUploader(
            store.images,
            viewModelScope,
            onStatus = { status -> progress.update { it.copy(photo = status) } },
            onUploaded = { id -> edit { it.copy(photo = it.photo.with(id)) } },
        )

    init {
        if (id != null) {
            follow(store.observe(id), progress.map { it.status }) {
                it.value?.let(entered::follow)
                stored.value = it
            }
        }
        viewModelScope.launch { auth.logins.collect { progress.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(BeanForm()) }.collect { copyTexts() }
        }
    }

    private fun current(): BeanFormUiState {
        val options = BeanFormOptions(roasters.toChoices(), flavorTags.toChoices(), origins.items())
        return mapState(key, entered.form.value, options, progress.value, loadError())
    }

    /** Why the values of an existing bean are not there. */
    private fun loadError(): ErrorMessage? =
        stored.value.toShow(refresh.status.value)?.leftOrNull()?.toMessage()

    private fun onShown() {
        load()
        loadRoasters()
        loadFlavorTags()
        origins.refresh.start()
    }

    /** Asks the server for newer values. A form that was changed keeps what the user entered. */
    fun load() {
        if (id != null) refresh.start()
    }

    /** Asks the server for the roasters to choose from. */
    fun loadRoasters() = roasters.refresh.start()

    /** Asks the server for the flavour tags to choose from. */
    fun loadFlavorTags() = flavorTags.refresh.start()

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (BeanForm) -> BeanForm) {
        if (current().canEdit) entered.keep(change(entered.current()))
    }

    /**
     * Stores the bean, after its roaster when that is new. Every attempt uses the ids of the first,
     * so trying again does not store either twice.
     */
    fun save() {
        copyTexts()
        if (!current().canSave) return
        val ids = entered.form.value.ids ?: newIds()
        val sent = entered.form.value.copy(ids = ids)
        entered.keep(sent)
        send { store.save(sent, ids) }
    }

    /** Deletes the existing bean. */
    fun delete() {
        if (id == null || !current().canEdit) return
        val shown = entered.form.value
        send(SendStatus.Deleted) { store.delete(id, shown) }
    }

    private fun send(
        success: SendStatus = SendStatus.Done,
        request: suspend () -> Either<DomainError, Unit>,
    ) {
        progress.update { it.copy(status = SendStatus.Sending) }
        viewModelScope.launch {
            val status = request().fold({ SendStatus.Failed(it.toMessage()) }, { success })
            progress.update { it.copy(status = status) }
        }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        if (current().canEdit) edit { it } else texts.show(entered.form.value)
    }

    /** The rows of one [part] of the catalog to choose from. */
    private inner class Suggested<T>(rows: Flow<Stored<List<T>>>, part: DataPart) {
        private val stored: StateFlow<Stored<List<T>>?> =
            rows.stateWhileSubscribed(viewModelScope, null)
        val refresh = Refresh(viewModelScope) { choices.refresher.refresh(setOf(part)) }

        /** Emits when there is something else to choose from. */
        val changes: Flow<*> = combine(stored, refresh.status, ::Pair)

        fun toChoices(): Choices<T> = stored.value.toChoices(refresh.status.value)

        fun items(): ImmutableList<T> = stored.value?.value.orEmpty().toImmutableList()
    }
}

private fun DomainError.toMessage() = toCatalogErrorMessage(notFound = ErrorMessage.BeanNotFound)

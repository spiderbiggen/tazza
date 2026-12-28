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
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import com.spiderbiggen.tazza.presentation.photos.PhotoUploader
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toCatalogErrorMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val savedState: SavedStateHandle,
    private val mapState: MapBeanFormUiState,
    private val newIds: () -> NewBeanIds = {
        NewBeanIds(key.id ?: BeanId(newId()), RoasterId(newId()))
    },
) : ViewModel() {
    private val id = key.id
    private val form = MutableStateFlow(storedForm())
    private val options = MutableStateFlow(BeanFormOptions())
    private val progress = MutableStateFlow(FormProgress())
    val state: StateFlow<BeanFormUiState> = stateFrom(form, options, progress, current = ::current)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = BeanFormTexts(form.value)

    /** Uploads a photo and puts it in the form. */
    val photos =
        PhotoUploader(
            store.images,
            viewModelScope,
            onStatus = { status -> progress.update { it.copy(photo = status) } },
            onUploaded = { id -> edit { it.copy(photo = it.photo.with(id)) } },
        )

    init {
        load()
        loadRoasters()
        loadFlavorTags()
        viewModelScope.launch {
            choices.origins.getOrigins().onRight { origins ->
                options.update { it.copy(origins = origins.toImmutableList()) }
            }
        }
        viewModelScope.launch { auth.logins.collect { progress.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(BeanForm()) }.collect { copyTexts() }
        }
    }

    private fun current() = mapState(key, form.value, options.value, progress.value)

    /** Loads the values of an existing bean, unless they were filled in before. */
    fun load() {
        if (id == null || current().hasForm) return
        progress.update { it.copy(loadError = null) }
        viewModelScope.launch {
            store
                .load(id)
                .onLeft { error -> progress.update { it.copy(loadError = error.toMessage()) } }
                .onRight(::keep)
        }
    }

    /** Loads the roasters to choose from. */
    fun loadRoasters() {
        options.update { it.copy(roasters = Choices.Loading) }
        viewModelScope.launch {
            val loaded = choices.roasters.getRoasters().toChoices()
            options.update { it.copy(roasters = loaded) }
        }
    }

    /** Loads the flavour tags to choose from. */
    fun loadFlavorTags() {
        options.update { it.copy(flavorTags = Choices.Loading) }
        viewModelScope.launch {
            val loaded = choices.flavorTags.getFlavorTags().toChoices()
            options.update { it.copy(flavorTags = loaded) }
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (BeanForm) -> BeanForm) {
        if (current().canEdit) keep(change(texts.copyInto(form.value)))
    }

    /**
     * Stores the bean, after its roaster when that is new. Every attempt uses the ids of the first,
     * so trying again does not store either twice.
     */
    fun save() {
        copyTexts()
        if (!current().canSave) return
        val ids = form.value.ids ?: newIds()
        val sent = form.value.copy(ids = ids)
        keep(sent)
        send { store.save(sent, ids) }
    }

    /** Deletes the existing bean. */
    fun delete() {
        if (id == null || !current().canEdit) return
        val shown = form.value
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

    private fun keep(changed: BeanForm) {
        savedState.store(FORM, changed)
        texts.show(changed)
        form.value = changed
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        if (current().canEdit) edit { it } else texts.show(form.value)
    }

    private fun storedForm(): BeanForm =
        savedState.load(FORM)
            ?: BeanForm(name = key.name.orEmpty(), barcode = key.barcode.orEmpty())

    private companion object {
        const val FORM = "form"
    }
}

private fun DomainError.toMessage() = toCatalogErrorMessage(notFound = ErrorMessage.BeanNotFound)

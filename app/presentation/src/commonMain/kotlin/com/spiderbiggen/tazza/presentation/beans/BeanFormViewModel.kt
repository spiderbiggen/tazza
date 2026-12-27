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
import com.spiderbiggen.tazza.presentation.afterLogin
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import com.spiderbiggen.tazza.presentation.photos.PhotoUploader
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toCatalogErrorMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val loadError: ErrorMessage? = null,
    val isSending: Boolean = false,
    val sendError: ErrorMessage? = null,
    val savedBean: BeanId? = null,
    val isDeleted: Boolean = false,
    val photo: PhotoStatus = PhotoStatus.Idle,
    val isUnknownBarcode: Boolean = false,
) {
    /** False while the values of an existing bean are not there. */
    val hasForm: Boolean
        get() = isNew || form.isStarted

    /** False from the moment the bean is sent, so what is stored is what the user sees. */
    val canEdit: Boolean
        get() = hasForm && !isSending && savedBean == null && !isDeleted

    val canSave: Boolean
        get() = canEdit && form.canSave && photo != PhotoStatus.Uploading
}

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
    private val newIds: () -> NewBeanIds = {
        NewBeanIds(key.id ?: BeanId(newId()), RoasterId(newId()))
    },
) : ViewModel() {
    private val id = key.id
    private val mutableState =
        MutableStateFlow(
            BeanFormUiState(
                storedForm(),
                isNew = id == null,
                isUnknownBarcode = key.barcode != null,
            )
        )
    val state: StateFlow<BeanFormUiState> = mutableState.asStateFlow()

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = BeanFormTexts(state.value.form)

    /** Uploads a photo and puts it in the form. */
    val photos =
        PhotoUploader(
            store.images,
            viewModelScope,
            onStatus = { status -> mutableState.update { it.copy(photo = status) } },
            onUploaded = { id -> edit { it.copy(photo = it.photo.with(id)) } },
        )

    init {
        load()
        loadRoasters()
        loadFlavorTags()
        viewModelScope.launch {
            choices.origins.getOrigins().onRight { origins ->
                mutableState.update { it.copy(origins = origins.toImmutableList()) }
            }
        }
        viewModelScope.launch { auth.logins.collect { clearLoginError() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(BeanForm()) }.collect { copyTexts() }
        }
    }

    /** Loads the values of an existing bean, unless they were filled in before. */
    fun load() {
        if (id == null || state.value.hasForm) return
        mutableState.update { it.copy(loadError = null) }
        viewModelScope.launch {
            store
                .load(id)
                .onLeft { error -> mutableState.update { it.copy(loadError = error.toMessage()) } }
                .onRight(::keep)
        }
    }

    /** Loads the roasters to choose from. */
    fun loadRoasters() {
        mutableState.update { it.copy(roasters = Choices.Loading) }
        viewModelScope.launch {
            val loaded = choices.roasters.getRoasters().toChoices()
            mutableState.update { it.copy(roasters = loaded) }
        }
    }

    /** Loads the flavour tags to choose from. */
    fun loadFlavorTags() {
        mutableState.update { it.copy(flavorTags = Choices.Loading) }
        viewModelScope.launch {
            val loaded = choices.flavorTags.getFlavorTags().toChoices()
            mutableState.update { it.copy(flavorTags = loaded) }
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (BeanForm) -> BeanForm) {
        if (state.value.canEdit) keep(change(texts.copyInto(state.value.form)))
    }

    /**
     * Stores the bean, after its roaster when that is new. Every attempt uses the ids of the first,
     * so trying again does not store either twice.
     */
    fun save() {
        copyTexts()
        if (!state.value.canSave) return
        val ids = state.value.form.ids ?: newIds()
        val form = state.value.form.copy(ids = ids)
        keep(form)
        send({ store.save(form, ids) }) { it.copy(savedBean = ids.bean) }
    }

    /** Deletes the existing bean. */
    fun delete() {
        if (id != null && state.value.canEdit) {
            val form = state.value.form
            send({ store.delete(id, form) }) { it.copy(isDeleted = true) }
        }
    }

    private fun send(
        request: suspend () -> Either<DomainError, Unit>,
        onSuccess: (BeanFormUiState) -> BeanFormUiState,
    ) {
        mutableState.update { it.copy(isSending = true, sendError = null) }
        viewModelScope.launch {
            val result = request()
            mutableState.update { current ->
                result
                    .fold(
                        { current.copy(sendError = it.toMessage()) },
                        { onSuccess(current) },
                    )
                    .copy(isSending = false)
            }
        }
    }

    private fun keep(form: BeanForm) {
        savedState.store(FORM, form)
        texts.show(form)
        mutableState.update { it.copy(form = form) }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        if (state.value.canEdit) edit { it } else texts.show(state.value.form)
    }

    private fun clearLoginError() = mutableState.update {
        it.copy(sendError = it.sendError.afterLogin(), photo = it.photo.afterLogin())
    }

    private fun storedForm(): BeanForm =
        savedState.load(FORM)
            ?: BeanForm(name = key.name.orEmpty(), barcode = key.barcode.orEmpty())

    private companion object {
        const val FORM = "form"
    }
}

private fun DomainError.toMessage() = toCatalogErrorMessage(notFound = ErrorMessage.BeanNotFound)

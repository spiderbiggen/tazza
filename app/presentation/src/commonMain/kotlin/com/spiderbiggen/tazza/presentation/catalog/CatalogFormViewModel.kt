package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.StoredForm
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoUploader
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toCatalogErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The form for a shared roaster, grinder model or brewer model, new or existing as the [key] says.
 * Every attempt to save it uses the id in the [key].
 */
internal class CatalogFormViewModel(
    private val key: CatalogFormKey,
    private val store: CatalogStore,
    private val auth: AuthRepository,
    savedState: SavedStateHandle,
    images: ImageRepository,
    private val mapState: MapCatalogFormUiState,
) : ViewModel() {
    private val progress = MutableStateFlow(FormProgress())
    private val stored = MutableStateFlow<Stored<CatalogForm?>?>(null)
    private val refresh = Refresh(viewModelScope) { store.refresh(key.id) }

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = CatalogTexts()
    private val entered =
        StoredForm(
            EnteredValues(savedState, CatalogForm.serializer()),
            texts,
            if (key.isNew) store.newForm else CatalogForm(),
        )
    val state: StateFlow<CatalogFormUiState> =
        stateFrom(
            entered.form,
            progress,
            stored,
            refresh.status,
            onShown = ::load,
            current = ::current,
        )

    /** Uploads the logo of a roaster and puts it in the form. */
    val photos =
        PhotoUploader(
            images,
            viewModelScope,
            onStatus = { status -> progress.update { it.copy(photo = status) } },
            onUploaded = { id -> edit { it.copy(photo = it.photo.with(id)) } },
        )

    init {
        if (!key.isNew) {
            follow(store.observe(key.id), progress.map { it.status }) {
                it.value?.let(entered::follow)
                stored.value = it
            }
        }
        viewModelScope.launch { auth.logins.collect { progress.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(CatalogForm()) }.collect { copyTexts() }
        }
    }

    private fun current() = mapState(key, entered.form.value, progress.value, loadError())

    /** Why the values of an existing row are not there. */
    private fun loadError(): ErrorMessage? =
        stored.value.toShow(refresh.status.value)?.leftOrNull()?.toMessage()

    /** Asks the server for newer values. A form that was changed keeps what the user entered. */
    fun load() {
        if (!key.isNew) refresh.start()
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (CatalogForm) -> CatalogForm) {
        if (current().canEdit) entered.keep(change(entered.current()))
    }

    fun save() {
        copyTexts()
        val current = current()
        if (current.canSave) send { store.save(key.id, current.form) }
    }

    /** Deletes the existing row. */
    fun delete() {
        val current = current()
        if (!key.isNew && current.canEdit) send { store.delete(key.id, current.form) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        progress.update { it.copy(status = SendStatus.Sending) }
        viewModelScope.launch {
            val status = request().fold({ SendStatus.Failed(it.toMessage()) }, { SendStatus.Done })
            progress.update { it.copy(status = status) }
        }
    }

    /** Brings the form up to date with the fields, or undoes what was typed when it is locked. */
    private fun copyTexts() {
        if (current().canEdit) edit { it } else texts.show(entered.form.value)
    }
}

private fun DomainError.toMessage() = toCatalogErrorMessage(notFound = ErrorMessage.NotInCatalog)

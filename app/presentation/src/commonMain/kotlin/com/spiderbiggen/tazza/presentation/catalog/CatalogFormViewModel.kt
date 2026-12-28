package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoUploader
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toCatalogErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val savedState: SavedStateHandle,
    images: ImageRepository,
    private val mapState: MapCatalogFormUiState,
) : ViewModel() {
    private val form =
        MutableStateFlow(
            savedState.load<CatalogForm>(FORM) ?: if (key.isNew) store.newForm else CatalogForm()
        )
    private val progress = MutableStateFlow(FormProgress())
    val state: StateFlow<CatalogFormUiState> = stateFrom(form, progress, current = ::current)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = CatalogTexts(form.value)

    /** Uploads the logo of a roaster and puts it in the form. */
    val photos =
        PhotoUploader(
            images,
            viewModelScope,
            onStatus = { status -> progress.update { it.copy(photo = status) } },
            onUploaded = { id -> edit { it.copy(photo = it.photo.with(id)) } },
        )

    init {
        load()
        viewModelScope.launch { auth.logins.collect { progress.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(CatalogForm()) }.collect { copyTexts() }
        }
    }

    private fun current() = mapState(key, form.value, progress.value)

    /** Loads the values of an existing row, unless they were filled in before. */
    fun load() {
        if (current().hasForm) return
        progress.update { it.copy(loadError = null) }
        viewModelScope.launch {
            store
                .load(key.id)
                .onLeft { error -> progress.update { it.copy(loadError = error.toMessage()) } }
                .onRight(::keep)
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (CatalogForm) -> CatalogForm) {
        if (current().canEdit) keep(change(texts.copyInto(form.value)))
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

    private fun keep(changed: CatalogForm) {
        savedState.store(FORM, changed)
        texts.show(changed)
        form.value = changed
    }

    /** Brings the form up to date with the fields, or undoes what was typed when it is locked. */
    private fun copyTexts() {
        if (current().canEdit) edit { it } else texts.show(form.value)
    }

    private companion object {
        const val FORM = "form"
    }
}

private fun DomainError.toMessage() = toCatalogErrorMessage(notFound = ErrorMessage.NotInCatalog)

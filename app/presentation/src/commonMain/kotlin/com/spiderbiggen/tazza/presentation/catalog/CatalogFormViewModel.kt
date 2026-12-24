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
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoUploader
import com.spiderbiggen.tazza.presentation.toCatalogErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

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
) : ViewModel() {
    private val mutableState: MutableStateFlow<CatalogFormUiState>
    val state: StateFlow<CatalogFormUiState>

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts: CatalogTexts

    /** Uploads the logo of a roaster and puts it in the form. */
    val photos =
        PhotoUploader(
            images,
            viewModelScope,
            onStatus = { status -> mutableState.update { it.copy(photo = status) } },
            onUploaded = { id -> edit { it.copy(photo = it.photo.with(id)) } },
        )

    init {
        val saved = savedState.get<String>(FORM)?.let { Json.decodeFromString<CatalogForm>(it) }
        val form = saved ?: if (key.isNew) store.newForm else CatalogForm()
        mutableState =
            MutableStateFlow(CatalogFormUiState(key.kind, key.isNew, form, store.isComplete(form)))
        state = mutableState.asStateFlow()
        texts = CatalogTexts(form)
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(CatalogForm()) }.collect { copyTexts() }
        }
    }

    /** Loads the values of an existing row, unless they were filled in before. */
    fun load() {
        if (state.value.hasForm) return
        mutableState.update { it.copy(loadError = null) }
        viewModelScope.launch {
            store
                .load(key.id)
                .onLeft { error -> mutableState.update { it.copy(loadError = error.toMessage()) } }
                .onRight(::keep)
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (CatalogForm) -> CatalogForm) {
        if (state.value.canEdit) keep(change(texts.copyInto(state.value.form)))
    }

    fun save() {
        copyTexts()
        val current = state.value
        if (current.canSave) send { store.save(key.id, current.form) }
    }

    /** Deletes the existing row. */
    fun delete() {
        val current = state.value
        if (!key.isNew && current.canEdit) send { store.delete(key.id, current.form) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        mutableState.update { it.copy(isSending = true, sendError = null) }
        viewModelScope.launch {
            val result = request()
            mutableState.update {
                it.copy(
                    isSending = false,
                    isDone = result.isRight(),
                    sendError = result.leftOrNull()?.toMessage(),
                )
            }
        }
    }

    private fun keep(form: CatalogForm) {
        savedState[FORM] = Json.encodeToString(form)
        texts.show(form)
        mutableState.update { it.copy(form = form, isComplete = store.isComplete(form)) }
    }

    /** Brings the form up to date with the fields, or undoes what was typed when it is locked. */
    private fun copyTexts() {
        if (state.value.canEdit) edit { it } else texts.show(state.value.form)
    }

    private fun onLogin() = mutableState.update {
        val sendError = it.sendError.takeIf { error -> error != ErrorMessage.LoginExpired }
        it.copy(sendError = sendError, photo = it.photo.afterLogin())
    }

    private companion object {
        const val FORM = "form"
    }
}

private fun DomainError.toMessage() = toCatalogErrorMessage(notFound = ErrorMessage.NotInCatalog)

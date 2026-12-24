package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.afterLogin
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The form for a grinder or brewer the user owns, new or existing as the [key] says. Every attempt
 * to save it uses the id in the [key].
 */
internal class GearFormViewModel(
    private val key: GearFormKey,
    private val store: GearStore,
    private val auth: AuthRepository,
    private val changes: CatalogChanges,
    private val savedState: SavedStateHandle,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val mutableState = MutableStateFlow(GearFormUiState(key.kind, key.isNew, storedForm()))
    val state: StateFlow<GearFormUiState> = mutableState.asStateFlow()

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = GearTexts(state.value.form)

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        // The user can add a model that is not listed.
        if (key.isNew) viewModelScope.launch { changes.changes.collect { load() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(GearForm()) }.collect { copyTexts() }
        }
    }

    /** Loads the models to choose from, or the values of existing gear. */
    fun load() {
        mutableState.update { it.copy(models = Choices.Loading) }
        viewModelScope.launch {
            if (key.isNew) {
                val models = store.getModels().toChoices()
                mutableState.update { it.copy(models = models) }
                return@launch
            }
            loadStored()
                .onLeft { error ->
                    val message = error.toPersonalErrorMessage(ErrorMessage.GearNotFound)
                    mutableState.update { it.copy(models = Choices.Failed(message)) }
                }
                .onRight { (gear, model) -> showStored(gear, model) }
        }
    }

    private suspend fun loadStored(): Either<DomainError, Pair<OwnGear, GearModel>> = either {
        val gear = store.getOwn(key.id).bind()
        val model = store.getModels().bind().find { it.id == gear.modelId }
        gear to ensureNotNull(model) { DomainError.NotFound }
    }

    private fun showStored(gear: OwnGear, model: GearModel) {
        mutableState.update {
            it.copy(
                models = Choices.Loaded(persistentListOf(model)),
                calibratedAt = gear.calibratedAt,
            )
        }
        store(state.value.form.startedFrom(gear))
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (GearForm) -> GearForm) {
        if (state.value.canEdit) store(change(texts.copyInto(state.value.form)))
    }

    /** Stores the grinder or brewer. */
    fun save() {
        copyTexts()
        val current = state.value
        if (!current.canSave) return
        val gear = current.form.toGear(key.id, current.calibratedAt, now) ?: return
        send { store.save(gear) }
    }

    /** Deletes the existing grinder or brewer. */
    fun delete() {
        if (!key.isNew && state.value.canEdit) send { store.delete(key.id) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        mutableState.update { it.copy(isSending = true, sendError = null) }
        viewModelScope.launch {
            val error = request().leftOrNull()?.toPersonalErrorMessage(ErrorMessage.GearNotFound)
            mutableState.update {
                it.copy(isSending = false, sendError = error, isDone = error == null)
            }
        }
    }

    private fun store(form: GearForm) {
        savedState.store(FORM, form)
        texts.show(form)
        mutableState.update { it.copy(form = form) }
    }

    /** Brings the form up to date with the fields, or undoes what was typed when it is locked. */
    private fun copyTexts() {
        if (state.value.canEdit) edit { it } else texts.show(state.value.form)
    }

    private fun onLogin() {
        mutableState.update {
            it.copy(sendError = it.sendError.afterLogin())
        }
        if (state.value.models == Choices.Failed(ErrorMessage.LoginExpired)) load()
    }

    private fun storedForm(): GearForm = savedState.load(FORM) ?: GearForm(modelId = key.modelId)

    private companion object {
        const val FORM = "form"
    }
}

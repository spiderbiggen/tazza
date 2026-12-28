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
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val mapState: MapGearFormUiState,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val form = MutableStateFlow(savedState.load(FORM) ?: GearForm(modelId = key.modelId))
    private val models = MutableStateFlow<Choices<GearModel>>(Choices.Loading)
    private val calibratedAt = MutableStateFlow<Instant?>(null)
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<GearFormUiState> =
        stateFrom(form, models, calibratedAt, status, current = ::current)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = GearTexts(form.value)

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        // The user can add a model that is not listed.
        if (key.isNew) viewModelScope.launch { changes.changes.collect { load() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(GearForm()) }.collect { copyTexts() }
        }
    }

    private fun current() =
        mapState(key, form.value, models.value, calibratedAt.value, status.value)

    /** Loads the models to choose from, or the values of existing gear. */
    fun load() {
        models.value = Choices.Loading
        viewModelScope.launch {
            if (key.isNew) {
                models.value = store.getModels().toChoices()
                return@launch
            }
            loadStored()
                .onLeft { error ->
                    val message = error.toPersonalErrorMessage(ErrorMessage.GearNotFound)
                    models.value = Choices.Failed(message)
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
        calibratedAt.value = gear.calibratedAt
        store(form.value.startedFrom(gear))
        models.value = Choices.Loaded(persistentListOf(model))
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (GearForm) -> GearForm) {
        if (current().canEdit) store(change(texts.copyInto(form.value)))
    }

    /** Stores the grinder or brewer. */
    fun save() {
        copyTexts()
        val current = current()
        if (!current.canSave) return
        val gear = current.form.toGear(key.id, current.calibratedAt, now) ?: return
        send { store.save(gear) }
    }

    /** Deletes the existing grinder or brewer. */
    fun delete() {
        if (!key.isNew && current().canEdit) send { store.delete(key.id) }
    }

    private fun send(request: suspend () -> Either<DomainError, Unit>) {
        status.value = SendStatus.Sending
        viewModelScope.launch {
            status.value =
                request()
                    .fold(
                        {
                            SendStatus.Failed(it.toPersonalErrorMessage(ErrorMessage.GearNotFound))
                        },
                        { SendStatus.Done },
                    )
        }
    }

    private fun store(changed: GearForm) {
        savedState.store(FORM, changed)
        texts.show(changed)
        form.value = changed
    }

    /** Brings the form up to date with the fields, or undoes what was typed when it is locked. */
    private fun copyTexts() {
        if (current().canEdit) edit { it } else texts.show(form.value)
    }

    private fun onLogin() {
        status.update { it.afterLogin() }
        if (models.value == Choices.Failed(ErrorMessage.LoginExpired)) load()
    }

    private companion object {
        const val FORM = "form"
    }
}

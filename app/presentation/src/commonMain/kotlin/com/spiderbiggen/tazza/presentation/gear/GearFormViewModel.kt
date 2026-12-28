package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.StoredForm
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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
    refresher: Refresher,
    savedState: SavedStateHandle,
    private val mapState: MapGearFormUiState,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val loaded = MutableStateFlow<Stored<LoadedGear?>?>(null)
    private val refresh =
        Refresh(viewModelScope) {
            val own = if (key.isNew) emptySet() else setOf(store.ownPart)
            refresher.refresh(own + store.modelPart)
        }
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = GearTexts()
    private val entered =
        StoredForm(
            EnteredValues(savedState, GearForm.serializer()),
            texts,
            GearForm(modelId = key.modelId),
        )

    val state: StateFlow<GearFormUiState> =
        stateFrom(
            entered.form,
            loaded,
            refresh.status,
            status,
            onShown = ::load,
            current = ::current,
        )

    init {
        val gear =
            if (key.isNew) store.models().map(::choices)
            else combine(store.models(), store.own(key.id), ::existing)
        follow(gear, status) {
            // Newer values go in the form before the screen shows it.
            if (it.isComplete) it.value?.own?.let { own -> entered.follow(own.toForm()) }
            loaded.value = it
        }
        viewModelScope.launch { auth.logins.collect { onLogin() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(GearForm()) }.collect { copyTexts() }
        }
    }

    private fun current() =
        mapState(
            key,
            entered.form.value,
            shownModels(),
            loaded.value?.value?.own?.calibratedAt,
            status.value,
        )

    /** Asks the server for newer data. A form that was changed keeps what the user entered. */
    fun load() = refresh.start()

    /** The user can add a model that is not listed, so what there is can always be chosen from. */
    private fun choices(models: Stored<List<GearModel>>): Stored<LoadedGear?> = models.map { all ->
        LoadedGear(all).takeIf { models.isComplete || all.isNotEmpty() }
    }

    private fun existing(
        models: Stored<List<GearModel>>,
        own: Stored<OwnGear?>,
    ): Stored<LoadedGear?> {
        val model = models.value.find { it.id == own.value?.modelId }
        return if (model != null) own.map { LoadedGear(listOf(model), it) }
        else Stored(null, own.isComplete && (own.value == null || models.isComplete))
    }

    private fun shownModels(): Choices<GearModel> =
        loaded.value
            .toShow(refresh.status.value.during(status.value), showsPart = key.isNew)
            ?.fold(
                {
                    Choices.Failed(
                        if (key.isNew) it.toErrorMessage()
                        else it.toPersonalErrorMessage(ErrorMessage.GearNotFound)
                    )
                },
                { Choices.Loaded(it.models.toImmutableList()) },
            ) ?: Choices.Loading

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (GearForm) -> GearForm) {
        if (current().canEdit) entered.keep(change(entered.current()))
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

    /** Brings the form up to date with the fields, or undoes what was typed when it is locked. */
    private fun copyTexts() {
        if (current().canEdit) edit { it } else texts.show(entered.form.value)
    }

    private fun onLogin() {
        status.update { it.afterLogin() }
        if (shownModels() == Choices.Failed(ErrorMessage.LoginExpired)) refresh.restart()
    }
}

/** The [models] to choose from. For existing gear that is only the one of its [own] values. */
private data class LoadedGear(val models: List<GearModel>, val own: OwnGear? = null)

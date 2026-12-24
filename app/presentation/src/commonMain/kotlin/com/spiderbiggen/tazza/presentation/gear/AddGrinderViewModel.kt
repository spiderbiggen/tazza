package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What the user entered. It is saved as a whole, so it survives the system ending the app. */
@Serializable
internal data class AddGrinderForm(
    val modelId: String? = null,
    val nickname: String = "",
    val notes: String = "",
)

/** The text fields of the grinder form, starting with the texts of [form]. */
@Stable
internal class AddGrinderTexts(form: AddGrinderForm = AddGrinderForm()) {
    val nickname = TextFieldState(form.nickname)
    val notes = TextFieldState(form.notes)

    /** The [form] with the texts that are in the fields now. */
    fun copyInto(form: AddGrinderForm): AddGrinderForm =
        form.copy(nickname = nickname.text.toString(), notes = notes.text.toString())

    /** Puts the texts of [form] in the fields. */
    fun show(form: AddGrinderForm) {
        nickname.show(form.nickname)
        notes.show(form.notes)
    }
}

/** What the grinder form shows. */
internal data class AddGrinderUiState(
    val form: AddGrinderForm = AddGrinderForm(),
    val models: Choices<GrinderModel> = Choices.Loading,
    val isSaving: Boolean = false,
    val saveError: ErrorMessage? = null,
    val isSaved: Boolean = false,
) {
    /** False from the moment the grinder is sent, so what is stored is what the user sees. */
    val canEdit: Boolean
        get() = !isSaving && !isSaved

    val canSave: Boolean
        get() = canEdit && form.modelId != null
}

/** The form to add a grinder the user owns. Every attempt to save it uses this [id]. */
internal class AddGrinderViewModel(
    private val id: UserGrinderId,
    private val grinders: GrinderRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AddGrinderUiState(storedForm()))
    val state: StateFlow<AddGrinderUiState> = mutableState.asStateFlow()

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = AddGrinderTexts(state.value.form)

    init {
        loadModels()
        viewModelScope.launch { auth.logins.collect { clearLoginError() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(AddGrinderForm()) }.collect { copyTexts() }
        }
    }

    /** Loads the models to choose from. */
    fun loadModels() {
        mutableState.update { it.copy(models = Choices.Loading) }
        viewModelScope.launch {
            val loaded = grinders.getModels().toChoices()
            mutableState.update { it.copy(models = loaded) }
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (AddGrinderForm) -> AddGrinderForm) {
        if (state.value.canEdit) store(change(texts.copyInto(state.value.form)))
    }

    /** Stores the grinder. */
    fun save() {
        copyTexts()
        if (!state.value.canSave) return
        val form = state.value.form
        val modelId = form.modelId ?: return
        val grinder =
            UserGrinder(
                id = id,
                modelId = GrinderModelId(modelId),
                nickname = form.nickname.trim().ifEmpty { null },
                calibratedAt = null,
                notes = form.notes.trim().ifEmpty { null },
            )
        mutableState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result = grinders.saveGrinder(grinder)
            mutableState.update { current ->
                result
                    .fold(
                        { current.copy(saveError = it.toPersonalErrorMessage()) },
                        { current.copy(isSaved = true) },
                    )
                    .copy(isSaving = false)
            }
        }
    }

    private fun store(form: AddGrinderForm) {
        savedState[FORM] = Json.encodeToString(form)
        texts.show(form)
        mutableState.update { it.copy(form = form) }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        if (state.value.canEdit) edit { it } else texts.show(state.value.form)
    }

    private fun clearLoginError() = mutableState.update {
        if (it.saveError == ErrorMessage.LoginExpired) it.copy(saveError = null) else it
    }

    private fun storedForm(): AddGrinderForm =
        savedState.get<String>(FORM)?.let { Json.decodeFromString(it) } ?: AddGrinderForm()

    private companion object {
        const val FORM = "form"
    }
}

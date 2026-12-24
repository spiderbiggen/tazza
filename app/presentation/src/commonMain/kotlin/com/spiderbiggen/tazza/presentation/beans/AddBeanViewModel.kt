package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.domain.usecases.SaveBean
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.toChoices
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** What the bean form shows. [savedBean] is set once the bean is stored. */
internal data class AddBeanUiState(
    val form: AddBeanForm = AddBeanForm(),
    val roasters: Choices<Roaster> = Choices.Loading,
    val flavorTags: Choices<FlavorTag> = Choices.Loading,
    val isSaving: Boolean = false,
    val saveError: ErrorMessage? = null,
    val savedBean: BeanId? = null,
) {
    /** False from the moment the bean is sent, so what is stored is what the user sees. */
    val canEdit: Boolean
        get() = !isSaving && savedBean == null

    val canSave: Boolean
        get() = canEdit && form.canSave
}

/** The form to add a bean to the shared catalog, with a new roaster if needed. */
internal class AddBeanViewModel(
    private val saveBean: SaveBean,
    private val roasters: RoasterRepository,
    private val flavorTags: FlavorTagRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val newIds: () -> NewBeanIds = { NewBeanIds(bean = newId(), roaster = newId()) },
) : ViewModel() {
    private val mutableState = MutableStateFlow(AddBeanUiState(storedForm()))
    val state: StateFlow<AddBeanUiState> = mutableState.asStateFlow()

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = AddBeanTexts(state.value.form)

    init {
        loadRoasters()
        loadFlavorTags()
        viewModelScope.launch { auth.logins.collect { clearLoginError() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(AddBeanForm()) }.collect { copyTexts() }
        }
    }

    /** Loads the roasters to choose from. */
    fun loadRoasters() {
        mutableState.update { it.copy(roasters = Choices.Loading) }
        viewModelScope.launch {
            val loaded = roasters.getRoasters().toChoices()
            mutableState.update { it.copy(roasters = loaded) }
        }
    }

    /** Loads the flavour tags to choose from. */
    fun loadFlavorTags() {
        mutableState.update { it.copy(flavorTags = Choices.Loading) }
        viewModelScope.launch {
            val loaded = flavorTags.getFlavorTags().toChoices()
            mutableState.update { it.copy(flavorTags = loaded) }
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (AddBeanForm) -> AddBeanForm) {
        if (state.value.canEdit) store(change(texts.copyInto(state.value.form)))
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
        store(form)
        mutableState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val bean = form.toBean(ids)
            val result = saveBean(bean, form.toNewRoaster(ids))
            mutableState.update { current ->
                result
                    .fold(
                        { current.copy(saveError = it.toPersonalErrorMessage()) },
                        { current.copy(savedBean = bean.id) },
                    )
                    .copy(isSaving = false)
            }
        }
    }

    private fun store(form: AddBeanForm) {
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

    private fun storedForm(): AddBeanForm =
        savedState.get<String>(FORM)?.let { Json.decodeFromString(it) } ?: AddBeanForm()

    private companion object {
        const val FORM = "form"
    }
}

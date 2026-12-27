package com.spiderbiggen.tazza.presentation.imports

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.afterLogin
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Reads a shop and adds the beans that the user chooses to the shared catalog. */
internal class ShopImportViewModel(
    private val imports: ShopImportRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ShopImportUiState())
    val state: StateFlow<ShopImportUiState> = mutableState.asStateFlow()

    val address = TextFieldState(savedState.get<String>(ADDRESS).orEmpty())

    /** The name of the roaster, which the shop may have wrong. */
    val roasterName = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { address.text.toString() }
                .collect { text ->
                    savedState[ADDRESS] = text
                    mutableState.update { it.copy(hasAddress = text.isNotBlank()) }
                }
        }
        viewModelScope.launch {
            snapshotFlow { roasterName.text.isNotBlank() }
                .collect { hasName -> mutableState.update { it.copy(hasRoasterName = hasName) } }
        }
        viewModelScope.launch { auth.logins.collect { clearLoginErrors() } }
    }

    /** Reads the shop at the [address]. It replaces the one that is shown when that works. */
    fun read() {
        if (!state.value.canRead) return
        mutableState.update { it.copy(isReading = true, readError = null, addError = null) }
        viewModelScope.launch {
            imports
                .readShop(address.text.toString().trim())
                .onLeft { error ->
                    mutableState.update {
                        it.copy(isReading = false, readError = error.toReadMessage())
                    }
                }
                .onRight(::show)
        }
    }

    private fun show(shop: ShopImport) {
        roasterName.show(shop.roasterName)
        mutableState.update { ShopImportUiState(it.hasAddress, shop, it.hasRoasterName) }
    }

    /** Chooses the bean, or not when it was chosen. */
    fun toggle(id: BeanId) {
        val product = state.value.products.find { it.bean.id == id } ?: return
        if (!state.value.canChoose(product)) return
        mutableState.update {
            val chosen = if (id in it.chosen) it.chosen - id else it.chosen + id
            it.copy(chosen = chosen.toImmutableSet())
        }
    }

    /** Chooses every coffee, or nothing when they all were. */
    fun toggleAll() {
        if (!state.value.canEdit) return
        mutableState.update {
            it.copy(chosen = if (it.chosen.containsAll(it.all)) persistentSetOf() else it.all)
        }
    }

    /** Shows or hides what does not look like coffee. What is hidden is not chosen. */
    fun toggleOther() {
        if (!state.value.canEdit) return
        mutableState.update { old ->
            val new = old.copy(showsOther = !old.showsOther)
            val shown = new.products.map { it.bean.id }.toSet()
            new.copy(chosen = (new.chosen intersect shown).toImmutableSet())
        }
    }

    /** Adds the chosen beans. Trying again does not add them twice. */
    fun add() {
        val current = state.value
        val shop = current.shop ?: return
        if (!current.canAdd) return
        mutableState.update { it.copy(isAdding = true, addError = null) }
        viewModelScope.launch {
            val added =
                imports.addBeans(shop.id, roasterName.text.toString().trim(), current.chosen)
            mutableState.update {
                it.copy(
                    isAdding = false,
                    isDone = added.isRight(),
                    addError =
                        added.leftOrNull()?.toPersonalErrorMessage(ErrorMessage.ShopReadAgain),
                )
            }
        }
    }

    private fun clearLoginErrors() = mutableState.update {
        it.copy(
            readError = it.readError.afterLogin(),
            addError = it.addError.afterLogin(),
        )
    }

    private companion object {
        const val ADDRESS = "address"
    }
}

private fun DomainError.toReadMessage(): ErrorMessage =
    when {
        this is DomainError.Invalid -> ErrorMessage.NotAShop
        // The server did answer, so it is the shop.
        this == DomainError.Unavailable() -> ErrorMessage.ShopUnavailable
        else -> toPersonalErrorMessage()
    }

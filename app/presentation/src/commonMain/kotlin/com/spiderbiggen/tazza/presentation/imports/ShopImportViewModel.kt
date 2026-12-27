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
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toggle
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Reads a shop and adds the beans that the user chooses to the shared catalog. */
internal class ShopImportViewModel(
    private val imports: ShopImportRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapShopImportUiState,
) : ViewModel() {
    private val shop = MutableStateFlow<ShopImport?>(null)
    private val selection = MutableStateFlow(ShopSelection())
    private val fields = MutableStateFlow(FilledFields())
    private val request = MutableStateFlow<ImportRequest>(ImportRequest.Idle)
    val state: StateFlow<ShopImportUiState> =
        stateFrom(shop, selection, fields, request, current = ::current)

    val address = TextFieldState(savedState.get<String>(ADDRESS).orEmpty())

    /** The name of the roaster, which the shop may have wrong. */
    val roasterName = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { address.text.toString() }
                .collect { text ->
                    savedState[ADDRESS] = text
                    fields.update { it.copy(hasAddress = text.isNotBlank()) }
                }
        }
        viewModelScope.launch {
            snapshotFlow { roasterName.text.isNotBlank() }
                .collect { hasName -> fields.update { it.copy(hasRoasterName = hasName) } }
        }
        viewModelScope.launch { auth.logins.collect { request.update { it.afterLogin() } } }
    }

    private fun current() = mapState(shop.value, selection.value, fields.value, request.value)

    /** Reads the shop at the [address]. It replaces the one that is shown when that works. */
    fun read() {
        if (!current().canRead) return
        request.value = ImportRequest.Reading
        viewModelScope.launch {
            request.value =
                imports
                    .readShop(address.text.toString().trim())
                    .onRight(::show)
                    .fold({ ImportRequest.ReadFailed(it.toReadMessage()) }, { ImportRequest.Idle })
        }
    }

    private fun show(read: ShopImport) {
        roasterName.show(read.roasterName)
        selection.value = ShopSelection()
        shop.value = read
    }

    /** Chooses the bean, or not when it was chosen. */
    fun toggle(id: BeanId) {
        val row = current().products.find { it.product.bean.id == id }
        if (row?.canToggle == true) selection.update { it.copy(chosen = it.chosen.toggle(id)) }
    }

    /** Chooses every coffee, or nothing when they all were. */
    fun toggleAll() {
        val shown = current()
        if (!shown.canEdit) return
        val hasAll = shown.chosen.containsAll(shown.all)
        selection.update { it.copy(chosen = if (hasAll) persistentSetOf() else shown.all) }
    }

    /** Shows or hides what does not look like coffee. What is hidden is not chosen. */
    fun toggleOther() {
        if (!current().canEdit) return
        selection.update { it.copy(showsOther = !it.showsOther) }
        val shown = current().products.map { it.product.bean.id }.toSet()
        selection.update { it.copy(chosen = (it.chosen intersect shown).toPersistentSet()) }
    }

    /** Adds the chosen beans. Trying again does not add them twice. */
    fun add() {
        val current = current()
        val shop = current.shop ?: return
        if (!current.canAdd) return
        request.value = ImportRequest.Adding
        viewModelScope.launch {
            request.value =
                imports
                    .addBeans(shop.id, roasterName.text.toString().trim(), current.chosen)
                    .fold(
                        {
                            val message = it.toPersonalErrorMessage(ErrorMessage.ShopReadAgain)
                            ImportRequest.AddFailed(message)
                        },
                        { ImportRequest.Done },
                    )
        }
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

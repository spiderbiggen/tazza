package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.isSameBarcode
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.usecases.GetCatalog
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the catalog screen shows for this [selection]. */
internal data class CatalogUiState(
    val selection: CatalogSelection = CatalogSelection(),
    val content: CatalogContent = CatalogContent.Loading,
)

internal sealed interface CatalogContent {
    data object Loading : CatalogContent

    data class Failed(val message: ErrorMessage) : CatalogContent

    /**
     * The [matches] of the selection. [hasBags] is true when it is known which beans the user has
     * an open bag of, and [isIncomplete] when a part of the catalog could not be loaded. [user] is
     * null when nobody is logged in or it is not known who.
     */
    data class Loaded(
        val matches: CatalogMatches,
        val options: BeanFilterOptions = BeanFilterOptions(),
        val hasBags: Boolean = false,
        val isIncomplete: Boolean = false,
        val user: User? = null,
    ) : CatalogContent
}

/** What the catalog has for a barcode. */
internal sealed interface FoundBarcode {
    data object Unknown : FoundBarcode

    data class OneBean(val id: BeanId) : FoundBarcode

    data object SeveralBeans : FoundBarcode
}

/**
 * Loads the catalog when created and after a change in it, so returning to it does not load it
 * again. Searching and filtering happen here, on what was loaded.
 */
internal class CatalogViewModel(
    private val getCatalog: GetCatalog,
    private val changes: CatalogChanges,
    private val bags: BagRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val selection = MutableStateFlow(storedSelection())

    /** Null while the catalog is loading. */
    private val catalog = MutableStateFlow<Either<ErrorMessage, LoadedCatalog>?>(null)

    private val personal = MutableStateFlow(PersonalPart())

    /** What is in the search field. Typing in it changes the selection in [state]. */
    val search = TextFieldState(selection.value.query)

    /**
     * The catalog and the selection. Each time the screen is shown the user and their bags are
     * loaded, and the catalog too when it could not be updated before.
     */
    val state: StateFlow<CatalogUiState> =
        combine(selection, catalog, personal, ::toUiState)
            .onStart {
                if (isOutdated && loading?.isActive != true) load()
                loadPersonal()
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                CatalogUiState(selection.value),
            )

    private var loading: Job? = null

    /** True from a change in the catalog until the catalog has been loaded since. */
    private var isOutdated = false

    init {
        load()
        viewModelScope.launch {
            changes.changes.collect {
                isOutdated = true
                load()
            }
        }
        viewModelScope.launch {
            snapshotFlow { search.text.toString() }
                .collect { text ->
                    select { it.copy(query = text) }
                }
        }
    }

    /** True when this device has a login. The server may still reject it. */
    suspend fun isLoggedIn(): Boolean = auth.isLoggedIn()

    /** Changes what is searched for and filtered on. */
    fun select(change: (CatalogSelection) -> CatalogSelection) {
        val changed = change(selection.value)
        savedState.store(SELECTION, changed)
        selection.value = changed
        search.show(changed.query)
    }

    /** Looks for beans with this [barcode]. When several have it, the catalog shows those. */
    fun find(barcode: String): FoundBarcode {
        val beans = catalog.value?.getOrNull()?.catalog?.beans.orEmpty().map { it.bean }
        val found = beans.filter { bean ->
            bean.barcode?.let { isSameBarcode(it, barcode) } == true
        }
        return when (found.size) {
            0 -> FoundBarcode.Unknown
            1 -> FoundBarcode.OneBean(found.first().id)
            else -> {
                // Without the zeros, so it matches however each was stored.
                select { CatalogSelection(barcode.trimStart('0'), CatalogType.Beans) }
                FoundBarcode.SeveralBeans
            }
        }
    }

    /** Loads the catalog again, unless a load is still running. */
    fun retry() {
        if (loading?.isActive == true) return
        if (catalog.value?.isLeft() == true) catalog.value = null
        load()
    }

    /** Loads the catalog. What is already shown stays until the new one is there. */
    private fun load() {
        // One that started before the change may not have it.
        loading?.cancel()
        loading = viewModelScope.launch {
            val loaded = getCatalog().map(::LoadedCatalog).mapLeft { it.toErrorMessage() }
            if (loaded.isRight()) isOutdated = false
            if (loaded.isRight() || catalog.value?.isRight() != true) catalog.value = loaded
        }
    }

    private fun loadPersonal() {
        viewModelScope.launch {
            if (!auth.isLoggedIn()) {
                personal.value = PersonalPart()
                return@launch
            }
            launch {
                val open = bags.getBags().getOrNull()?.filter { !it.isFinished }
                val beans = open?.map { it.beanId }?.toSet()
                personal.update { it.copy(openBagBeans = beans) }
            }
            launch {
                val user = auth.getUser().getOrNull()
                personal.update { it.copy(user = user) }
            }
        }
    }

    private fun storedSelection(): CatalogSelection =
        savedState.load(SELECTION) ?: CatalogSelection()

    private companion object {
        const val SELECTION = "selection"
    }
}

/** The filter options follow from the whole [catalog], so not from what is typed. */
private class LoadedCatalog(val catalog: Catalog) {
    val options = catalog.beanFilterOptions()
}

/** What belongs to the user. Everything is null when they are logged out or it is not known. */
private data class PersonalPart(val openBagBeans: Set<BeanId>? = null, val user: User? = null)

private fun toUiState(
    selection: CatalogSelection,
    loaded: Either<ErrorMessage, LoadedCatalog>?,
    personal: PersonalPart,
): CatalogUiState =
    CatalogUiState(
        selection,
        loaded?.fold(
            { CatalogContent.Failed(it) },
            {
                CatalogContent.Loaded(
                    matches = selection.applyTo(it.catalog, personal.openBagBeans),
                    options = it.options,
                    hasBags = personal.openBagBeans != null,
                    isIncomplete = it.catalog.isIncomplete,
                    user = personal.user,
                )
            },
        ) ?: CatalogContent.Loading,
    )

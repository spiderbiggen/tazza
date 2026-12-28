package com.spiderbiggen.tazza.presentation.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recommendation
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveHome
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toShow
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** What Home shows. */
internal sealed interface HomeUiState {
    data object LoggedOut : HomeUiState

    data object Loading : HomeUiState

    /** What there is to brew, and the [recommendation], which is null without an open bag. */
    data class Content(
        val home: Home,
        val recommendation: Recommendation?,
        val today: LocalDate,
    ) : HomeUiState

    data class Error(val message: ErrorMessage) : HomeUiState
}

/**
 * Shows what is on the device, and asks the server for newer data each time [state] is collected
 * again. What the user chose is saved, and what they did not choose follows from their brews.
 */
internal class HomeViewModel(
    observeHome: ObserveHome,
    private val refresher: Refresher,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapHomeUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val isLoggedIn = MutableStateFlow(true)
    private val home: StateFlow<Stored<Home>?> =
        observeHome().stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveHome.parts) }
    val state: StateFlow<HomeUiState> =
        stateFrom(
            isLoggedIn,
            home,
            refresh.status,
            choice(BAG),
            choice(METHOD),
            choice(GRINDER),
            choice(BREWER),
            choice(DOSE),
            onShown = ::load,
            current = ::current,
        )

    private fun choice(key: String): StateFlow<String?> = savedState.getStateFlow(key, null)

    private fun current(): HomeUiState =
        mapState(
            isLoggedIn.value,
            home.value.toShow(refresh.status.value),
            HomeChoice(
                choice(BAG).value?.let(::BagId),
                choice(METHOD).value?.let(::MethodId),
                choice(GRINDER).value?.let(::UserGrinderId),
                choice(BREWER).value?.let(::UserBrewerId),
                savedState.load(DOSE),
            ),
            currentDay(),
        )

    fun chooseBag(id: BagId) = savedState.set(BAG, id.value)

    fun chooseMethod(id: MethodId) = savedState.set(METHOD, id.value)

    fun chooseGrinder(id: UserGrinderId) = savedState.set(GRINDER, id.value)

    fun chooseBrewer(id: UserBrewerId) = savedState.set(BREWER, id.value)

    /** Makes the recommended recipe with [doseG] of coffee, until the recipe is changed. */
    fun chooseDose(doseG: Double) {
        val content = current() as? HomeUiState.Content
        val id = content?.recommendation?.recipe?.id
        val recipe = content?.home?.recipes?.find { it.id == id } ?: return
        savedState.store(DOSE, ChosenDose(recipe.id, recipe.doseG, doseG))
    }

    /** Asks the server for newer data. What is already shown stays until that is there. */
    fun load() {
        viewModelScope.launch {
            isLoggedIn.value = auth.isLoggedIn()
            if (isLoggedIn.value) refresh.start()
        }
    }

    private companion object {
        const val BAG = "bag"
        const val METHOD = "method"
        const val GRINDER = "grinder"
        const val BREWER = "brewer"
        const val DOSE = "dose"
    }
}

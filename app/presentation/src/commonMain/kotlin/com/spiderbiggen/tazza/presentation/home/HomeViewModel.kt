package com.spiderbiggen.tazza.presentation.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recommendation
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.usecases.GetHome
import com.spiderbiggen.tazza.domain.usecases.recommend
import com.spiderbiggen.tazza.domain.usecases.scaledTo
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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

/** The coffee the user wants in the recipe with this [recipeId], which had [storedG] then. */
@Serializable
private data class ChosenDose(val recipeId: String, val storedG: Double, val doseG: Double)

private fun HomeUiState.Content.with(chosen: ChosenDose): HomeUiState.Content {
    val recipe = recommendation?.recipe
    val isSame = recipe?.id?.value == chosen.recipeId && recipe.doseG == chosen.storedG
    return if (!isSame) this
    else copy(recommendation = recommendation.copy(recipe = recipe.scaledTo(chosen.doseG)))
}

/**
 * Loads everything each time [state] is collected again, because the other screens change it. There
 * is no stop timeout, so a quick return after a change loads it too. What the user chose is saved,
 * and what they did not choose follows from their brews.
 */
internal class HomeViewModel(
    private val getHome: GetHome,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val loaded = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> =
        combine(loaded, choice(BAG), choice(METHOD), choice(GRINDER), choice(BREWER)) {
                state,
                bag,
                method,
                grinder,
                brewer ->
                if (state !is HomeUiState.Content) state
                else
                    state.copy(
                        recommendation =
                            state.home.recommend(
                                bag?.let(::BagId),
                                method?.let(::MethodId),
                                grinder?.let(::UserGrinderId),
                                brewer?.let(::UserBrewerId),
                            )
                    )
            }
            .combine(choice(DOSE)) { state, dose ->
                val chosen = dose?.let { Json.decodeFromString<ChosenDose>(it) }
                if (state is HomeUiState.Content && chosen != null) state.with(chosen) else state
            }
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                HomeUiState.Loading,
            )

    private var loading: Job? = null

    private fun choice(key: String): StateFlow<String?> = savedState.getStateFlow(key, null)

    fun chooseBag(id: BagId) = savedState.set(BAG, id.value)

    fun chooseMethod(id: MethodId) = savedState.set(METHOD, id.value)

    fun chooseGrinder(id: UserGrinderId) = savedState.set(GRINDER, id.value)

    fun chooseBrewer(id: UserBrewerId) = savedState.set(BREWER, id.value)

    /** Makes the recommended recipe with [doseG] of coffee, until the recipe is changed. */
    fun chooseDose(doseG: Double) {
        val content = state.value as? HomeUiState.Content
        val id = content?.recommendation?.recipe?.id
        val recipe = content?.home?.recipes?.find { it.id == id } ?: return
        savedState.store(DOSE, ChosenDose(recipe.id.value, recipe.doseG, doseG))
    }

    /** Loads everything. What is already shown stays until the new data is there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (!auth.isLoggedIn()) {
                loaded.value = HomeUiState.LoggedOut
                return@launch
            }
            if (loaded.value !is HomeUiState.Content) loaded.value = HomeUiState.Loading
            loaded.value =
                getHome()
                    .fold(
                        { HomeUiState.Error(it.toPersonalErrorMessage()) },
                        { HomeUiState.Content(it, recommendation = null, currentDay()) },
                    )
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

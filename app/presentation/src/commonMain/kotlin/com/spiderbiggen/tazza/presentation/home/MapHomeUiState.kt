package com.spiderbiggen.tazza.presentation.home

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Recommendation
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.recommend
import com.spiderbiggen.tazza.domain.usecases.scaledTo
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** What the user chose on Home. What is null follows from their brews. */
internal data class HomeChoice(
    val bag: BagId? = null,
    val method: MethodId? = null,
    val grinder: UserGrinderId? = null,
    val brewer: UserBrewerId? = null,
    val dose: ChosenDose? = null,
)

/** The coffee the user wants in the recipe with this [recipeId], which had [storedG] then. */
@Serializable
internal data class ChosenDose(val recipeId: RecipeId, val storedG: Double, val doseG: Double)

/** Works out what Home shows. A home that is null is still loading. */
internal class MapHomeUiState {
    operator fun invoke(
        isLoggedIn: Boolean,
        home: Either<DomainError, Home>?,
        choice: HomeChoice,
        today: LocalDate,
    ): HomeUiState =
        when {
            !isLoggedIn -> HomeUiState.LoggedOut
            home == null -> HomeUiState.Loading
            else ->
                home.fold(
                    { HomeUiState.Error(it.toPersonalErrorMessage()) },
                    { HomeUiState.Content(it, it.recommendationFor(choice), today) },
                )
        }

    private fun Home.recommendationFor(choice: HomeChoice): Recommendation? {
        val found = recommend(choice.bag, choice.method, choice.grinder, choice.brewer)
        val recipe = found?.recipe
        val dose = choice.dose
        // A dose that was chosen before the recipe changed does not count any more.
        val isSame = recipe?.id == dose?.recipeId && recipe?.doseG == dose?.storedG
        return if (recipe == null || dose == null || !isSame) found
        else found.copy(recipe = recipe.scaledTo(dose.doseG))
    }
}

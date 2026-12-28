package com.spiderbiggen.tazza.presentation.brews

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** Works out what the brew section of a bean shows. Brews that are null are still loading. */
internal class MapBrewsUiState {
    operator fun invoke(isLoggedIn: Boolean, brews: Either<DomainError, BeanBrews>?): BrewsUiState =
        when {
            !isLoggedIn -> BrewsUiState.LoggedOut
            brews == null -> BrewsUiState.Loading
            else ->
                brews.fold(
                    { BrewsUiState.Error(it.toPersonalErrorMessage()) },
                    { it.toUiState() },
                )
        }
}

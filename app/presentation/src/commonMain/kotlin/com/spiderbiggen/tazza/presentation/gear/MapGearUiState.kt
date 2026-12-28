package com.spiderbiggen.tazza.presentation.gear

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** Works out what the Gear screen shows. Gear that is null is still loading. */
internal class MapGearUiState {
    operator fun invoke(isLoggedIn: Boolean, gear: Either<DomainError, Gear>?): GearUiState =
        when {
            !isLoggedIn -> GearUiState.LoggedOut
            gear == null -> GearUiState.Loading
            else ->
                gear.fold(
                    { GearUiState.Error(it.toPersonalErrorMessage()) },
                    { GearUiState.Content(it) },
                )
        }
}

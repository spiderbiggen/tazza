package com.spiderbiggen.tazza.presentation.bags

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.datetime.LocalDate

/** Works out what My bags shows. Bags that are null are still loading. */
internal class MapBagListUiState {
    operator fun invoke(
        isLoggedIn: Boolean,
        bags: Either<DomainError, Bags>?,
        today: LocalDate,
    ): BagListUiState =
        when {
            !isLoggedIn -> BagListUiState.LoggedOut
            bags == null -> BagListUiState.Loading
            else ->
                bags.fold(
                    { BagListUiState.Error(it.toPersonalErrorMessage()) },
                    { BagListUiState.Content(it, today) },
                )
        }
}

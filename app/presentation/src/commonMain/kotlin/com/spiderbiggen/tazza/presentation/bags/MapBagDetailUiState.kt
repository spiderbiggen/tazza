package com.spiderbiggen.tazza.presentation.bags

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BagDetail
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.datetime.LocalDate

/** Works out what the screen of a bag shows. A detail that is null is still loading. */
internal class MapBagDetailUiState {
    operator fun invoke(
        detail: Either<DomainError, BagDetail>?,
        today: LocalDate,
        change: SendStatus,
    ): BagDetailUiState =
        detail?.fold(
            { BagDetailUiState.Error(it.toPersonalErrorMessage(ErrorMessage.BagNotFound)) },
            {
                BagDetailUiState.Content(
                    it,
                    today,
                    canChange = change.allowsEdit(),
                    changeError = change.error(),
                )
            },
        ) ?: BagDetailUiState.Loading
}

package com.spiderbiggen.tazza.presentation.gear

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** Works out what the screen with grind settings shows. A form that is null is still loading. */
internal class MapGrindSettingsUiState {
    operator fun invoke(
        form: Either<DomainError, GrindSettingsForm>?,
        status: SendStatus,
    ): GrindSettingsUiState =
        form?.fold(
            { GrindSettingsUiState.Error(it.toPersonalErrorMessage(ErrorMessage.GearNotFound)) },
            {
                GrindSettingsUiState.Content(
                    form = it,
                    canEdit = status.allowsEdit(),
                    isSending = status == SendStatus.Sending,
                    sendError = status.error(),
                    isDone = status == SendStatus.Done,
                )
            },
        ) ?: GrindSettingsUiState.Loading
}

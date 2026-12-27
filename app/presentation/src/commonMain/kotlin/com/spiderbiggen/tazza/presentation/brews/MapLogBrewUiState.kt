package com.spiderbiggen.tazza.presentation.brews

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** What the log form starts from: the [start], and the [grinderError] of loading it again. */
internal data class LoadedStart(
    /** Null when the brew to correct is gone. */
    val start: BrewStart?,
    /** Why a grinder that may have been added is not here yet. */
    val grinderError: ErrorMessage? = null,
)

/** Works out what the log form shows. */
internal class MapLogBrewUiState {
    /** What is [loaded] is null while it is loading. */
    operator fun invoke(
        isCorrection: Boolean,
        loaded: Either<DomainError, LoadedStart>?,
        form: LogBrewForm,
        status: SendStatus,
    ): LogBrewUiState =
        loaded?.fold(
            { LogBrewUiState.Error(it.toPersonalErrorMessage(ErrorMessage.BeanNotFound)) },
            { (start, grinderError) ->
                if (start == null) LogBrewUiState.Error(ErrorMessage.BrewNotFound)
                else
                    LogBrewUiState.Content(
                        start = start,
                        form = form,
                        canEdit = status.allowsEdit(),
                        canSave = status.allowsEdit() && form.canSave(start),
                        isSaving = status == SendStatus.Sending,
                        saveError = status.error(),
                        grinderError = grinderError,
                        isDone = status == SendStatus.Done || status == SendStatus.Deleted,
                        isDeleted = status == SendStatus.Deleted,
                        isCorrection = isCorrection,
                    )
            },
        ) ?: LogBrewUiState.Loading
}

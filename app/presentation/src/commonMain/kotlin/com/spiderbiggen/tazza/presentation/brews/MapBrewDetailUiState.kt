package com.spiderbiggen.tazza.presentation.brews

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.toCorrect
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** Works out what the screen of a brew shows. */
internal class MapBrewDetailUiState {
    /** The brew with this [id] is one of those in [start], which is null while it is loading. */
    operator fun invoke(id: BrewId, start: Either<DomainError, BrewStart>?): BrewDetailUiState =
        start?.fold(
            { BrewDetailUiState.Error(it.toPersonalErrorMessage(ErrorMessage.BeanNotFound)) },
            { found ->
                val brew = found.brews.find { it.id == id }
                if (brew == null) BrewDetailUiState.Error(ErrorMessage.BrewNotFound)
                else BrewDetailUiState.Content(brew, found.toCorrect(brew))
            },
        ) ?: BrewDetailUiState.Loading
}

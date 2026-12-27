package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toErrorMessage

/** Works out what the bean detail screen shows. A detail that is null is still loading. */
internal class MapBeanDetailUiState {
    operator fun invoke(detail: Either<DomainError, BeanDetail>?): BeanDetailUiState =
        detail?.fold(
            { BeanDetailUiState.Error(it.toErrorMessage(notFound = ErrorMessage.BeanNotFound)) },
            { BeanDetailUiState.Content(it) },
        ) ?: BeanDetailUiState.Loading
}

package com.spiderbiggen.tazza.presentation.recipes

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** Works out what the recipe form shows. A form that is null is still loading. */
internal class MapRecipeFormUiState {
    operator fun invoke(
        isNew: Boolean,
        form: Either<DomainError, RecipeForm>?,
        status: SendStatus,
    ): RecipeFormUiState =
        form?.fold(
            { RecipeFormUiState.Error(it.toPersonalErrorMessage(ErrorMessage.RecipeNotFound)) },
            { RecipeFormUiState.Content(it, isNew, status, canEdit = status.allowsEdit()) },
        ) ?: RecipeFormUiState.Loading
}

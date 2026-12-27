package com.spiderbiggen.tazza.presentation.recipes

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage

/** Works out what the list of recipes shows. A book that is null is still loading. */
internal class MapRecipeListUiState {
    operator fun invoke(book: Either<DomainError, RecipeBook>?): RecipeListUiState =
        book?.fold(
            { RecipeListUiState.Error(it.toPersonalErrorMessage()) },
            { RecipeListUiState.Content(it) },
        ) ?: RecipeListUiState.Loading
}

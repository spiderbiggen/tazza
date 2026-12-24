package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe

/** The recipes to brew with. */
fun interface RecipeRepository {
    /** The built-in recipes and those of the logged-in user, without what others share. */
    suspend fun getRecipes(): Either<DomainError, List<Recipe>>
}

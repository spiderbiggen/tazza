package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow

/** The recipes to brew with. */
interface RecipeRepository {
    /** The built-in recipes and those of the logged-in user, without what others share. */
    fun recipes(): Flow<Stored<List<Recipe>>>

    /** Adds a recipe of the user's own, or replaces the one with its id. */
    suspend fun saveRecipe(recipe: Recipe): Either<DomainError, Unit>

    /** Deletes one of the user's own recipes. */
    suspend fun deleteRecipe(id: RecipeId): Either<DomainError, Unit>
}

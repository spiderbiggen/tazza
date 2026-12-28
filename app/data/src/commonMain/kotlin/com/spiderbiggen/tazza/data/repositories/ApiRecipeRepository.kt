package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ApiRecipeRepository(
    private val api: RecipesApi,
    private val data: RememberedData,
) : RecipeRepository {
    override fun recipes(): Flow<Stored<List<Recipe>>> =
        // The public ones are also those that users share, the logged-in user included.
        combine(data.publicRecipes.stored, data.ownRecipes.stored) { public, own ->
            Stored(
                public.value.filter { it.isBuiltIn } + own.value,
                public.isComplete && own.isComplete,
            )
        }

    override suspend fun saveRecipe(recipe: Recipe): Either<DomainError, Unit> =
        apiCall({ api.putUserRecipe(recipe.id.value, recipe.toApiFields()) }) {}
            .onRight { data.ownRecipes.refresh() }

    override suspend fun deleteRecipe(id: RecipeId): Either<DomainError, Unit> =
        apiCall({ api.deleteUserRecipe(id.value) }) {}.onRight { data.ownRecipes.refresh() }
}

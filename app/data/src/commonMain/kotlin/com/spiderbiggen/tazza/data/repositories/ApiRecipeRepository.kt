package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal class ApiRecipeRepository(private val api: RecipesApi) : RecipeRepository {
    override suspend fun getRecipes(): Either<DomainError, List<Recipe>> = coroutineScope {
        val public = async { apiCall({ api.listRecipes() }) { list -> list.map { it.toDomain() } } }
        val own = async {
            apiCall({ api.listUserRecipes() }) { list -> list.map { it.toDomain() } }
        }
        // The public ones are also those that users share, the logged-in user included.
        either { public.await().bind().filter { it.isBuiltIn } + own.await().bind() }
    }

    override suspend fun saveRecipe(recipe: Recipe): Either<DomainError, Unit> =
        apiCall({ api.putUserRecipe(recipe.id.value, recipe.toApiFields()) }) {}

    override suspend fun deleteRecipe(id: RecipeId): Either<DomainError, Unit> =
        apiCall({ api.deleteUserRecipe(id.value) }) {}
}

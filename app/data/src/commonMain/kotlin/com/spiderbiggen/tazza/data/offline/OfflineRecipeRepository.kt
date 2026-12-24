package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.api.model.RecipeFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal class OfflineRecipeRepository(
    private val rows: OfflineRows,
    private val api: RecipesApi,
) : RecipeRepository {
    override suspend fun getRecipes(): Either<DomainError, List<Recipe>> = coroutineScope {
        val shared = async { rows.shared(RowKind.SharedRecipes) { api.listRecipes() } }
        val own = async { rows.personal(RowKind.Recipes) }
        either {
            val builtIn = shared.await().bind().sortedByName { it.name }.map { it.toDomain() }
            builtIn.filter { it.isBuiltIn } +
                own.await().bind().sortedByName { it.name }.map { it.toDomain() }
        }
    }

    override suspend fun saveRecipe(recipe: Recipe): Either<DomainError, Unit> =
        rows.put(
            RowKind.Recipes,
            recipe.id.value,
            RecipeFields.serializer(),
            recipe.toApiFields(),
        )

    override suspend fun deleteRecipe(id: RecipeId): Either<DomainError, Unit> =
        rows.deletePersonal(RowKind.Recipes, id.value)
}

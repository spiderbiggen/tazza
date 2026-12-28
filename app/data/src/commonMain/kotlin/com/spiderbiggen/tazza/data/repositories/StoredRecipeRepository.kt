package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.Recipe as ApiRecipe
import com.spiderbiggen.tazza.data.api.model.RecipeFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class StoredRecipeRepository(private val rows: RowSource) : RecipeRepository {
    override fun recipes(): Flow<Stored<List<Recipe>>> =
        combine(
            rows.rows(RowKind.SharedRecipes),
            rows.rows(RowKind.Recipes),
        ) { shared, own ->
            Stored(
                shared.value.toRecipes().filter { it.isBuiltIn } + own.value.toRecipes(),
                shared.isComplete && own.isComplete,
            )
        }

    override suspend fun saveRecipe(recipe: Recipe): Either<DomainError, Unit> =
        rows.put(
            RowKind.Recipes,
            recipe.id.value,
            RecipeFields.serializer(),
            recipe.toApiFields(),
        )

    override suspend fun deleteRecipe(id: RecipeId): Either<DomainError, Unit> =
        rows.delete(RowKind.Recipes, id.value)

    private fun List<ApiRecipe>.toRecipes(): List<Recipe> = sortedByName {
        it.name
    }
        .map { it.toDomain() }
}

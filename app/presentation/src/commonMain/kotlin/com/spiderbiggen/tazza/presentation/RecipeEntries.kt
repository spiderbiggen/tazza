package com.spiderbiggen.tazza.presentation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Recommendation
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.MethodFormKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.navigation.RecipeFormKey
import com.spiderbiggen.tazza.presentation.navigation.RecipeListKey
import com.spiderbiggen.tazza.presentation.recipes.MethodFormScreen
import com.spiderbiggen.tazza.presentation.recipes.RecipeFormScreen
import com.spiderbiggen.tazza.presentation.recipes.RecipeListActions
import com.spiderbiggen.tazza.presentation.recipes.RecipeListScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The screens about recipes. */
internal fun EntryProviderScope<NavKey>.recipeEntries(navigator: Navigator) {
    entry<RecipeListKey> {
        RecipeListScreen(
            RecipeListActions(
                onOpen = { navigator.open(RecipeListKey, it.toFormKey()) },
                onAdd = {
                    navigator.open(RecipeListKey, RecipeFormKey(RecipeId(newId()), isNew = true))
                },
                onOpenMethod = {
                    navigator.open(RecipeListKey, MethodFormKey(it.id, isNew = false))
                },
                onAddMethod = {
                    navigator.open(RecipeListKey, MethodFormKey(MethodId(newId()), isNew = true))
                },
                onLogin = { navigator.open(RecipeListKey, LoginKey()) },
                onBack = navigator::goBack,
            )
        )
    }
    entry<MethodFormKey> { key ->
        MethodFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onDone = { navigator.close(key) },
        )
    }
    entry<RecipeFormKey> { key ->
        RecipeFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onDone = { navigator.close(key) },
        )
    }
}

/** An own recipe is corrected, and a built-in one is copied. */
private fun Recipe.toFormKey() =
    if (isBuiltIn) RecipeFormKey(RecipeId(newId()), isNew = true, copyOf = id)
    else RecipeFormKey(id, isNew = false)

/** The form for the recommended recipe, or for a new one when there is none for the method. */
internal fun Recommendation.toRecipeFormKey(): RecipeFormKey =
    recipe?.toFormKey() ?: RecipeFormKey(RecipeId(newId()), isNew = true, methodId = method.id)

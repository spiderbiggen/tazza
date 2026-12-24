package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.usecases.RecipeBook
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowDivider
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.gear.label
import com.spiderbiggen.tazza.presentation.preview.sampleBook
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.add_method
import com.spiderbiggen.tazza.presentation.resources.add_recipe
import com.spiderbiggen.tazza.presentation.resources.bag_recipe_amounts
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.methods_none
import com.spiderbiggen.tazza.presentation.resources.methods_own
import com.spiderbiggen.tazza.presentation.resources.recipe_for
import com.spiderbiggen.tazza.presentation.resources.recipes_builtin
import com.spiderbiggen.tazza.presentation.resources.recipes_builtin_hint
import com.spiderbiggen.tazza.presentation.resources.recipes_none
import com.spiderbiggen.tazza.presentation.resources.recipes_own
import com.spiderbiggen.tazza.presentation.resources.recipes_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the list of recipes can ask for. */
internal class RecipeListActions(
    val onOpen: (Recipe) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onOpenMethod: (Method) -> Unit = {},
    val onAddMethod: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The user's own recipes and the built-in ones, connected to their [viewModel]. */
@Composable
internal fun RecipeListScreen(
    actions: RecipeListActions,
    viewModel: RecipeListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RecipeListScreen(state, actions, onRetry = viewModel::load)
}

/** The recipes in the given [state]. */
@Composable
internal fun RecipeListScreen(
    state: RecipeListUiState,
    actions: RecipeListActions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.recipes_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(actions.onBack, stringResource(Res.string.go_back)) },
    ) { padding ->
        when (state) {
            RecipeListUiState.Loading -> LoadingState(Modifier.padding(padding))
            is RecipeListUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(onRetry, actions.onLogin, actions.onBack),
                    Modifier.padding(padding),
                )
            is RecipeListUiState.Content ->
                LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                    recipes(state.book, actions)
                    methods(state.book, actions)
                }
        }
    }
}

private fun LazyListScope.recipes(book: RecipeBook, actions: RecipeListActions) {
    val (builtIn, own) = book.recipes.partition { it.isBuiltIn }
    item(key = "own title") {
        SectionTitle(
            Res.string.recipes_own,
            Res.string.recipes_none.takeIf { own.isEmpty() },
        )
    }
    rows(own, book, actions.onOpen)
    item(key = "add button") {
        TextButton(actions.onAdd, Modifier.padding(horizontal = TazzaTheme.spacing.xs)) {
            Text(stringResource(Res.string.add_recipe))
        }
    }
    item(key = "built-in title") {
        SectionTitle(Res.string.recipes_builtin, Res.string.recipes_builtin_hint)
    }
    rows(builtIn, book, actions.onOpen)
}

private fun LazyListScope.methods(book: RecipeBook, actions: RecipeListActions) {
    val own = book.methods.filter { it.id in book.ownMethods }
    item(key = "methods title") {
        SectionTitle(
            Res.string.methods_own,
            Res.string.methods_none.takeIf { own.isEmpty() },
        )
    }
    itemsIndexed(own, key = { _, method -> method.id.value }) { index, method ->
        if (index > 0) RowDivider()
        ListRow(method.name, { actions.onOpenMethod(method) }) { Muted(method.category.label()) }
    }
    item(key = "add method") {
        TextButton(actions.onAddMethod, Modifier.padding(horizontal = TazzaTheme.spacing.xs)) {
            Text(stringResource(Res.string.add_method))
        }
    }
}

/** A row that opens what it is about, with [facts] below its [name]. */
@Composable
private fun ListRow(name: String, onClick: () -> Unit, facts: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = TazzaTheme.spacing.lg, vertical = TazzaTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs),
    ) {
        RowTitle(name)
        facts()
    }
}

@Composable
private fun SectionTitle(title: StringResource, hint: StringResource?) {
    Column(
        Modifier.padding(horizontal = TazzaTheme.spacing.lg).padding(top = TazzaTheme.spacing.lg)
    ) {
        Text(
            stringResource(title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        hint?.let { Muted(stringResource(it)) }
    }
}

private fun LazyListScope.rows(
    recipes: List<Recipe>,
    book: RecipeBook,
    onOpen: (Recipe) -> Unit,
) {
    itemsIndexed(recipes, key = { _, recipe -> recipe.id.value }) { index, recipe ->
        if (index > 0) RowDivider()
        ListRow(recipe.name, { onOpen(recipe) }) {
            val amounts =
                stringResource(
                    Res.string.bag_recipe_amounts,
                    formatNumber(recipe.doseG),
                    formatNumber(recipe.targetG),
                )
            val method = book.methods.find { it.id == recipe.methodId }?.name
            Muted(listOfNotNull(method, amounts).joinToString(" \u00B7 "))
            val purpose =
                listOfNotNull(
                    book.beans.find { it.id == recipe.beanId }?.name,
                    book.brewers.find { it.id == recipe.brewerId }?.fullName,
                )
            if (purpose.isNotEmpty()) {
                Muted(stringResource(Res.string.recipe_for, purpose.joinToString(" \u00B7 ")))
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun RecipeListPreview() {
    TazzaTheme { RecipeListScreen(RecipeListUiState.Content(sampleBook), RecipeListActions(), {}) }
}

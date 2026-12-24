package com.spiderbiggen.tazza.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import com.spiderbiggen.tazza.design.components.TazzaAccountButton
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import com.spiderbiggen.tazza.domain.usecases.recommend
import com.spiderbiggen.tazza.presentation.components.ErrorActions
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.mapping.toBrewAccent
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.account_title
import com.spiderbiggen.tazza.presentation.resources.all_recipes
import com.spiderbiggen.tazza.presentation.resources.bags_choose_bean
import com.spiderbiggen.tazza.presentation.resources.bags_open_empty
import com.spiderbiggen.tazza.presentation.resources.home_logged_out
import com.spiderbiggen.tazza.presentation.resources.home_recent
import com.spiderbiggen.tazza.presentation.resources.home_title
import com.spiderbiggen.tazza.presentation.resources.log_in
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What Home can ask for. */
internal class HomeActions(
    val onChooseBag: (BagId) -> Unit = {},
    val onChooseMethod: (MethodId) -> Unit = {},
    val onChooseGrinder: (UserGrinderId) -> Unit = {},
    val onChooseBrewer: (UserBrewerId) -> Unit = {},
    val onChooseDose: (Double) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onStartBrew: (Recommendation) -> Unit = {},
    val onLogBrew: (Recommendation) -> Unit = {},
    val onEditRecipe: (Recommendation) -> Unit = {},
    val onAllRecipes: () -> Unit = {},
    val onBeanClick: (BeanId) -> Unit = {},
    val onChooseBean: () -> Unit = {},
    val onAddGrinder: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onAccount: () -> Unit = {},
)

/** Where Home leads to. */
internal class HomeLinks(
    val onStartBrew: (Recommendation) -> Unit,
    val onLogBrew: (Recommendation) -> Unit,
    val onEditRecipe: (Recommendation) -> Unit,
    val onAllRecipes: () -> Unit,
    val onBeanClick: (BeanId) -> Unit,
    val onChooseBean: () -> Unit,
    val onAddGrinder: () -> Unit,
    val onLogin: () -> Unit,
    val onAccount: () -> Unit,
)

/** What to brew now and how, connected to its [viewModel]. */
@Composable
internal fun HomeScreen(links: HomeLinks, viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state,
        HomeActions(
            onChooseBag = viewModel::chooseBag,
            onChooseMethod = viewModel::chooseMethod,
            onChooseGrinder = viewModel::chooseGrinder,
            onChooseBrewer = viewModel::chooseBrewer,
            onChooseDose = viewModel::chooseDose,
            onRetry = viewModel::load,
            onStartBrew = links.onStartBrew,
            onLogBrew = links.onLogBrew,
            onEditRecipe = links.onEditRecipe,
            onAllRecipes = links.onAllRecipes,
            onBeanClick = links.onBeanClick,
            onChooseBean = links.onChooseBean,
            onAddGrinder = links.onAddGrinder,
            onLogin = links.onLogin,
            onAccount = links.onAccount,
        ),
    )
}

/** What to brew now and how, in the given [state]. */
@Composable
internal fun HomeScreen(state: HomeUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    TazzaScreen(
        title = { ScreenTitle(Res.string.home_title) },
        modifier = modifier,
        actions = {
            if (state != HomeUiState.LoggedOut) {
                TazzaAccountButton(actions.onAccount, stringResource(Res.string.account_title))
            }
        },
    ) { padding ->
        when (state) {
            HomeUiState.Loading -> LoadingState(Modifier.padding(padding))
            HomeUiState.LoggedOut ->
                MessageState(
                    stringResource(Res.string.home_logged_out),
                    Modifier.padding(padding),
                ) {
                    Button(actions.onLogin) { Text(stringResource(Res.string.log_in)) }
                }
            is HomeUiState.Error ->
                ErrorState(
                    state.message,
                    ErrorActions(actions.onRetry, actions.onLogin, onBack = {}),
                    Modifier.padding(padding),
                )
            is HomeUiState.Content -> HomeContent(state, actions, Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Content,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val home = state.home
    val recommendation = state.recommendation
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TazzaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
    ) {
        if (recommendation == null) {
            Muted(stringResource(Res.string.bags_open_empty))
            Button(actions.onChooseBean) { Text(stringResource(Res.string.bags_choose_bean)) }
        } else {
            BagCard(recommendation, home.bags, state.today) { actions.onChooseBag(it.bag.id) }
            TazzaTheme(brewAccent = recommendation.method.toBrewAccent()) {
                AccentChips(home.methods, recommendation.method, { it.name }) {
                    actions.onChooseMethod(it.id)
                }
                RecipeCard(recommendation, home, actions)
            }
        }
        TextButton(actions.onAllRecipes) { Text(stringResource(Res.string.all_recipes)) }
        if (home.recent.isNotEmpty()) {
            Column {
                Text(
                    stringResource(Res.string.home_recent),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                home.recent.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider()
                    RecentBrewRow(item) { actions.onBeanClick(item.brew.beanId) }
                }
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HomePreview() {
    val state = HomeUiState.Content(sampleHome, sampleHome.recommend(), sampleToday)
    TazzaTheme { HomeScreen(state, HomeActions()) }
}

@PreviewLightDark
@Composable
private fun HomeEmptyPreview() {
    val state = HomeUiState.Content(sampleHome.copy(bags = emptyList()), null, sampleToday)
    TazzaTheme { HomeScreen(state, HomeActions()) }
}

@PreviewLightDark
@Composable
private fun HomeLoggedOutPreview() {
    TazzaTheme { HomeScreen(HomeUiState.LoggedOut, HomeActions()) }
}

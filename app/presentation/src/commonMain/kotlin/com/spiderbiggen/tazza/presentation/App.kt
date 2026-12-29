package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.crossfade
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.Recommendation
import com.spiderbiggen.tazza.presentation.account.AccountScreen
import com.spiderbiggen.tazza.presentation.bags.BagDetailScreen
import com.spiderbiggen.tazza.presentation.bags.BagFormScreen
import com.spiderbiggen.tazza.presentation.bags.BagListActions
import com.spiderbiggen.tazza.presentation.bags.BagListScreen
import com.spiderbiggen.tazza.presentation.bags.ChooseBeanScreen
import com.spiderbiggen.tazza.presentation.beans.BeanDetailScreen
import com.spiderbiggen.tazza.presentation.brews.BrewDetailScreen
import com.spiderbiggen.tazza.presentation.brews.LogBrewScreen
import com.spiderbiggen.tazza.presentation.brews.toPlan
import com.spiderbiggen.tazza.presentation.catalog.CatalogLinks
import com.spiderbiggen.tazza.presentation.catalog.CatalogScreen
import com.spiderbiggen.tazza.presentation.components.ReadableWidth
import com.spiderbiggen.tazza.presentation.components.WindowWidth
import com.spiderbiggen.tazza.presentation.components.currentWindowWidth
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.home.HomeLinks
import com.spiderbiggen.tazza.presentation.home.HomeScreen
import com.spiderbiggen.tazza.presentation.login.LoginScreen
import com.spiderbiggen.tazza.presentation.navigation.AccountKey
import com.spiderbiggen.tazza.presentation.navigation.BagDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BagFormKey
import com.spiderbiggen.tazza.presentation.navigation.BagListKey
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.navigation.BrewDetailKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogKey
import com.spiderbiggen.tazza.presentation.navigation.ChooseBeanKey
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.navigation.HomeKey
import com.spiderbiggen.tazza.presentation.navigation.LogBrewKey
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.navigation.RecipeListKey
import com.spiderbiggen.tazza.presentation.navigation.TimerKey
import com.spiderbiggen.tazza.presentation.navigation.TwoPaneSceneStrategy
import com.spiderbiggen.tazza.presentation.navigation.detailPane
import com.spiderbiggen.tazza.presentation.navigation.listPane
import com.spiderbiggen.tazza.presentation.navigation.mainScreen
import com.spiderbiggen.tazza.presentation.navigation.navConfiguration
import com.spiderbiggen.tazza.presentation.navigation.slideClosed
import com.spiderbiggen.tazza.presentation.navigation.slideOpen
import com.spiderbiggen.tazza.presentation.navigation.slideWithGesture
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.pane_choose_bag
import com.spiderbiggen.tazza.presentation.resources.pane_choose_bean
import com.spiderbiggen.tazza.presentation.scan.LocalBarcodeScanner
import com.spiderbiggen.tazza.presentation.scan.rememberBarcodeScanner
import com.spiderbiggen.tazza.presentation.timer.TimerScreen
import com.spiderbiggen.tazza.presentation.timer.toTimerSetup
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The whole app. Koin must be started with [presentationModule] and the repositories. */
@Composable fun App() = AppRoot { Navigation() }

/** The theme, and what loads photos and scans barcodes, for the [content]. */
@Composable
internal fun AppRoot(content: @Composable () -> Unit) {
    val photoComponents = koinInject<ComponentRegistry>()
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context).components(photoComponents).crossfade(true).build()
    }
    val scanner = LocalBarcodeScanner.current ?: rememberBarcodeScanner()
    TazzaTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            CompositionLocalProvider(LocalBarcodeScanner provides scanner, content)
        }
    }
}

@Composable
private fun Navigation() {
    val backStack = rememberNavBackStack(navConfiguration, HomeKey)
    val navigator = remember(backStack) { Navigator(backStack) }
    val hasTwoPanes = currentWindowWidth() == WindowWidth.Expanded
    navigator.hasTwoPanes = hasTwoPanes
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    NavDisplay(
        backStack = backStack,
        onBack = navigator::goBack,
        // Saved state and a view model store per entry, so both end when their screen is popped.
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        transitionSpec = { slideOpen(slide) },
        popTransitionSpec = { slideClosed(slide) },
        predictivePopTransitionSpec = { slideWithGesture() },
        sceneStrategies =
            if (hasTwoPanes) listOf(TwoPaneSceneStrategy(navigator), SinglePaneSceneStrategy())
            else listOf(SinglePaneSceneStrategy()),
        entryProvider =
            entryProvider {
                homeEntry(navigator)
                beanEntries(navigator)
                catalogFormEntries(navigator)
                bagEntries(navigator)
                brewEntries(navigator)
                gearEntries(navigator)
                recipeEntries(navigator)
                loginEntries(navigator)
            },
    )
}

/** Opens [to] on top of [from], after a login when the user [isLoggedIn] is false. */
private fun Navigator.openPersonal(from: NavKey, to: NavKey, isLoggedIn: Boolean) =
    open(from, if (isLoggedIn) to else LoginKey(to))

private fun Brew.toKey() = BrewDetailKey(beanId, id)

private fun Recommendation.toTimerKey() = TimerKey(bag.bag.beanId, bag.bag.id, toTimerSetup())

private fun EntryProviderScope<NavKey>.homeEntry(navigator: Navigator) {
    entry<HomeKey>(metadata = mainScreen()) {
        WithMainBar(navigator, MainScreen.Home) {
            HomeScreen(
                HomeLinks(
                    onStartBrew = { navigator.open(HomeKey, it.toTimerKey()) },
                    onLogBrew = {
                        val bag = it.bag.bag
                        val key = LogBrewKey(bag.beanId, bag.id, it.toPlan())
                        navigator.open(HomeKey, key)
                    },
                    onEditRecipe = { navigator.open(HomeKey, it.toRecipeFormKey()) },
                    onAllRecipes = { navigator.open(HomeKey, RecipeListKey) },
                    onOpenBrew = { navigator.open(HomeKey, it.toKey()) },
                    onAddBag = { navigator.open(HomeKey, ChooseBeanKey) },
                    onAddGrinder = {
                        navigator.open(
                            HomeKey,
                            GearFormKey(GearKind.Grinder, newId(), isNew = true),
                        )
                    },
                    onLogin = { navigator.open(HomeKey, LoginKey()) },
                    onAccount = { navigator.open(HomeKey, AccountKey) },
                )
            )
        }
    }
}

private fun EntryProviderScope<NavKey>.beanEntries(navigator: Navigator) {
    entry<CatalogKey>(metadata = listPane(MainScreen.Catalog, Res.string.pane_choose_bean)) {
        WithMainBar(navigator, MainScreen.Catalog) {
            CatalogScreen(
                CatalogLinks(
                    onBeanClick = { navigator.open(CatalogKey, BeanDetailKey(it)) },
                    onAdd = { type, isLoggedIn ->
                        navigator.openPersonal(CatalogKey, addKey(type), isLoggedIn)
                    },
                    onAddBag = { id, isLoggedIn ->
                        navigator.openPersonal(CatalogKey, BagFormKey(id), isLoggedIn)
                    },
                    onUnknownBarcode = { barcode, isLoggedIn ->
                        val key = BeanFormKey(barcode = barcode)
                        navigator.openPersonal(CatalogKey, key, isLoggedIn)
                    },
                    onAddGear = { kind, model, isLoggedIn ->
                        val key = GearFormKey(kind, newId(), isNew = true, model)
                        navigator.openPersonal(CatalogKey, key, isLoggedIn)
                    },
                    onEdit = { kind, id ->
                        navigator.open(CatalogKey, CatalogFormKey(kind, id, isNew = false))
                    },
                ),
                ReadableWidth,
            )
        }
    }
    beanFormEntry(navigator) { key, id ->
        // A corrected bean is shown on its own screen, which is below the form.
        val from = navigator.current
        if (from == ChooseBeanKey) {
            navigator.open(from, BagFormKey(id))
            return@beanFormEntry
        }
        val detail = BeanDetailKey(id)
        if (from != null && from != detail) navigator.open(from, detail)
        // The user has a bag of it in their hand.
        if (key.barcode != null) navigator.open(detail, BagFormKey(id))
    }
    entry<BeanDetailKey>(metadata = ::detailPane) { key ->
        BeanDetailScreen(
            viewModel = koinViewModel { parametersOf(key.id) },
            onBack = navigator::goBack,
            onLogBrew = { navigator.openPersonal(key, LogBrewKey(key.id), it) },
            onOpenBrew = { navigator.open(key, it.toKey()) },
            onAddBag = { navigator.openPersonal(key, BagFormKey(key.id), it) },
            onLogin = { navigator.open(key, LoginKey()) },
            onEdit = { navigator.open(key, BeanFormKey(key.id)) },
        )
    }
}

private fun EntryProviderScope<NavKey>.bagEntries(navigator: Navigator) {
    entry<BagListKey>(metadata = listPane(MainScreen.Bags, Res.string.pane_choose_bag)) {
        WithMainBar(navigator, MainScreen.Bags) {
            BagListScreen(
                BagListActions(
                    onBagClick = { navigator.open(BagListKey, BagDetailKey(it)) },
                    onAddBag = { navigator.open(BagListKey, ChooseBeanKey) },
                    onBuyAgain = { navigator.open(BagListKey, BagFormKey(it)) },
                    onLogin = { navigator.open(BagListKey, LoginKey()) },
                )
            )
        }
    }
    entry<BagDetailKey>(metadata = ::detailPane) { key ->
        BagDetailScreen(
            viewModel = koinViewModel { parametersOf(key.id) },
            onBack = { navigator.close(key) },
            onLogin = { navigator.open(key, LoginKey()) },
            onBrew = { navigator.open(key, LogBrewKey(it.beanId, it.id)) },
            onStartRecipe = { navigator.open(key, it.toTimerKey()) },
            onOpenBrew = { navigator.open(key, it.toKey()) },
            onEdit = { navigator.open(key, BagFormKey(it.beanId, it.id)) },
        )
    }
    entry<ChooseBeanKey> {
        ChooseBeanScreen(
            onBack = navigator::goBack,
            onChoose = { navigator.open(ChooseBeanKey, BagFormKey(it)) },
            onNewBean = { name -> navigator.open(ChooseBeanKey, BeanFormKey(name = name)) },
            onUnknownBarcode = { navigator.open(ChooseBeanKey, BeanFormKey(barcode = it)) },
        )
    }
    entry<BagFormKey> { key ->
        BagFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onSaved = {
                // A new bag is shown among the others, a corrected one on its own screen.
                if (key.bagId != null) navigator.close(key)
                else if (navigator.current == key) navigator.showMain(BagListKey)
            },
            onDeleted = {
                navigator.close(key)
                key.bagId?.let { navigator.close(BagDetailKey(it)) }
            },
        )
    }
}

private fun EntryProviderScope<NavKey>.brewEntries(navigator: Navigator) {
    entry<BrewDetailKey> { key ->
        BrewDetailScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onEdit = { navigator.open(key, LogBrewKey(key.beanId, brewId = key.brewId)) },
            onLogin = { navigator.open(key, LoginKey()) },
        )
    }
    entry<LogBrewKey> { key ->
        LogBrewScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onAddGrinder = {
                navigator.open(key, GearFormKey(GearKind.Grinder, it.value, isNew = true))
            },
            onDone = {
                navigator.close(key)
                // The brew that the timer was for is done.
                (navigator.current as? TimerKey)?.let(navigator::close)
            },
            onDeleted = {
                navigator.close(key)
                key.brewId?.let { navigator.close(BrewDetailKey(key.beanId, it)) }
            },
        )
    }
    entry<TimerKey> { key ->
        TimerScreen(
            setup = key.setup,
            onBack = navigator::goBack,
            onLog = { navigator.open(key, LogBrewKey(key.beanId, key.bagId, it)) },
        )
    }
}

private fun EntryProviderScope<NavKey>.loginEntries(navigator: Navigator) {
    entry<AccountKey> {
        AccountScreen(
            onBack = navigator::goBack,
            onLogin = { navigator.open(AccountKey, LoginKey()) },
            onLoggedOut = { navigator.close(AccountKey) },
        )
    }
    entry<LoginKey> { key ->
        LoginScreen(
            onBack = navigator::goBack,
            onLoggedIn = {
                val next = key.continueTo
                if (next == null) navigator.close(key) else navigator.replace(key, next)
            },
        )
    }
}

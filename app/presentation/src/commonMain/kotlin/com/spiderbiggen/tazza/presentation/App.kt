package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.crossfade
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.NavigationIcon
import com.spiderbiggen.tazza.design.components.TazzaNavigationBar
import com.spiderbiggen.tazza.design.components.TazzaNavigationItem
import com.spiderbiggen.tazza.presentation.account.AccountScreen
import com.spiderbiggen.tazza.presentation.bags.BagDetailScreen
import com.spiderbiggen.tazza.presentation.bags.BagFormScreen
import com.spiderbiggen.tazza.presentation.bags.BagListActions
import com.spiderbiggen.tazza.presentation.bags.BagListScreen
import com.spiderbiggen.tazza.presentation.beans.BeanDetailScreen
import com.spiderbiggen.tazza.presentation.beans.BeanFormScreen
import com.spiderbiggen.tazza.presentation.brews.LogBrewScreen
import com.spiderbiggen.tazza.presentation.brews.toPlan
import com.spiderbiggen.tazza.presentation.catalog.AddToCatalogScreen
import com.spiderbiggen.tazza.presentation.catalog.CatalogFormScreen
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.catalog.CatalogLinks
import com.spiderbiggen.tazza.presentation.catalog.CatalogScreen
import com.spiderbiggen.tazza.presentation.gear.GearActions
import com.spiderbiggen.tazza.presentation.gear.GearFormScreen
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.gear.GearScreen
import com.spiderbiggen.tazza.presentation.home.HomeLinks
import com.spiderbiggen.tazza.presentation.home.HomeScreen
import com.spiderbiggen.tazza.presentation.imports.ShopImportScreen
import com.spiderbiggen.tazza.presentation.login.LoginScreen
import com.spiderbiggen.tazza.presentation.navigation.AccountKey
import com.spiderbiggen.tazza.presentation.navigation.AddToCatalogKey
import com.spiderbiggen.tazza.presentation.navigation.BagDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BagFormKey
import com.spiderbiggen.tazza.presentation.navigation.BagListKey
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogKey
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.navigation.GearKey
import com.spiderbiggen.tazza.presentation.navigation.HomeKey
import com.spiderbiggen.tazza.presentation.navigation.LogBrewKey
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.navigation.ShopImportKey
import com.spiderbiggen.tazza.presentation.navigation.TimerKey
import com.spiderbiggen.tazza.presentation.navigation.navConfiguration
import com.spiderbiggen.tazza.presentation.offline.OfflineNotice
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.catalog_title
import com.spiderbiggen.tazza.presentation.resources.main_bags
import com.spiderbiggen.tazza.presentation.resources.main_gear
import com.spiderbiggen.tazza.presentation.resources.main_home
import com.spiderbiggen.tazza.presentation.scan.LocalBarcodeScanner
import com.spiderbiggen.tazza.presentation.scan.rememberBarcodeScanner
import com.spiderbiggen.tazza.presentation.timer.TimerScreen
import com.spiderbiggen.tazza.presentation.timer.toTimerSetup
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The whole app. Koin must be started with [presentationModule] and the repositories. */
@Composable
fun App() {
    val photoComponents = koinInject<ComponentRegistry>()
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context).components(photoComponents).crossfade(true).build()
    }
    val scanner = LocalBarcodeScanner.current ?: rememberBarcodeScanner()
    TazzaTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            CompositionLocalProvider(LocalBarcodeScanner provides scanner) { Navigation() }
        }
    }
}

/** The screens in the bar at the bottom. The app starts on the first. */
private enum class MainScreen(
    val key: NavKey,
    val icon: NavigationIcon,
    val label: StringResource,
) {
    Home(HomeKey, NavigationIcon.Home, Res.string.main_home),
    Bags(BagListKey, NavigationIcon.Bag, Res.string.main_bags),
    Catalog(CatalogKey, NavigationIcon.Catalog, Res.string.catalog_title),
    Gear(GearKey, NavigationIcon.Gear, Res.string.main_gear),
}

@Composable
private fun Navigation() {
    val backStack = rememberNavBackStack(navConfiguration, HomeKey)
    val navigator = remember(backStack) { Navigator(backStack) }
    NavDisplay(
        backStack = backStack,
        onBack = navigator::goBack,
        // Saved state and a view model store per entry, so both end when their screen is popped.
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                homeEntry(navigator)
                beanEntries(navigator)
                catalogFormEntries(navigator)
                bagEntries(navigator)
                brewEntries(navigator)
                gearEntries(navigator)
                loginEntries(navigator)
            },
    )
}

/**
 * A main [screen] above the bar. The bar is part of the screen, so a list keeps its size, and with
 * it its place, while another screen moves over it.
 */
@Composable
private fun WithMainBar(navigator: Navigator, screen: MainScreen, content: @Composable () -> Unit) {
    Scaffold(
        bottomBar = {
            Column {
                OfflineNotice()
                TazzaNavigationBar {
                    MainScreen.entries.forEach {
                        TazzaNavigationItem(
                            selected = it == screen,
                            onClick = { navigator.showMain(it.key) },
                            icon = it.icon,
                            label = stringResource(it.label),
                        )
                    }
                }
            }
        },
        // The screen takes care of the other insets.
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) { content() }
    }
}

/** Opens [to] on top of [from], after a login when the user [isLoggedIn] is false. */
private fun Navigator.openPersonal(from: NavKey, to: NavKey, isLoggedIn: Boolean) =
    open(from, if (isLoggedIn) to else LoginKey(to))

private fun EntryProviderScope<NavKey>.homeEntry(navigator: Navigator) {
    entry<HomeKey> {
        WithMainBar(navigator, MainScreen.Home) {
            HomeScreen(
                HomeLinks(
                    onStartBrew = {
                        val bag = it.bag.bag
                        val key = TimerKey(bag.beanId.value, bag.id.value, it.toTimerSetup())
                        navigator.open(HomeKey, key)
                    },
                    onLogBrew = {
                        val bag = it.bag.bag
                        val key = LogBrewKey(bag.beanId.value, bag.id.value, it.toPlan())
                        navigator.open(HomeKey, key)
                    },
                    onBeanClick = { navigator.open(HomeKey, BeanDetailKey(it.value)) },
                    onChooseBean = { navigator.showMain(CatalogKey) },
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

/** Adding to and changing the shared catalog. Beans have a form of their own. */
private fun EntryProviderScope<NavKey>.catalogFormEntries(navigator: Navigator) {
    entry<AddToCatalogKey> {
        AddToCatalogScreen(
            onBack = navigator::goBack,
            onAddBean = { navigator.open(AddToCatalogKey, BeanFormKey()) },
            onAdd = {
                navigator.open(AddToCatalogKey, CatalogFormKey(it, newId(), isNew = true))
            },
            onImport = { navigator.open(AddToCatalogKey, ShopImportKey) },
        )
    }
    entry<ShopImportKey> {
        ShopImportScreen(
            viewModel = koinViewModel(),
            onBack = navigator::goBack,
            onLogin = { navigator.open(ShopImportKey, LoginKey()) },
            onDone = {
                navigator.close(ShopImportKey)
                navigator.close(AddToCatalogKey)
            },
        )
    }
    entry<CatalogFormKey> { key ->
        CatalogFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onDone = {
                navigator.close(key)
                navigator.close(AddToCatalogKey)
            },
        )
    }
}

private fun EntryProviderScope<NavKey>.beanEntries(navigator: Navigator) {
    entry<CatalogKey> {
        WithMainBar(navigator, MainScreen.Catalog) {
            CatalogScreen(
                CatalogLinks(
                    onBeanClick = { navigator.open(CatalogKey, BeanDetailKey(it.value)) },
                    onAdd = { navigator.openPersonal(CatalogKey, AddToCatalogKey, it) },
                    onAddBag = { id, isLoggedIn ->
                        navigator.openPersonal(CatalogKey, BagFormKey(id.value), isLoggedIn)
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
                )
            )
        }
    }
    entry<BeanFormKey> { key ->
        BeanFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onSaved = {
                navigator.close(key)
                navigator.close(AddToCatalogKey)
                // A corrected bean is shown on its own screen, which is below the form.
                val from = navigator.current
                val detail = BeanDetailKey(it.value)
                if (from != null && from != detail) navigator.open(from, detail)
                // The user has a bag of it in their hand.
                if (key.barcode != null) navigator.open(detail, BagFormKey(it.value))
            },
            onDeleted = {
                navigator.close(key)
                key.id?.let { navigator.close(BeanDetailKey(it)) }
            },
        )
    }
    entry<BeanDetailKey> { key ->
        BeanDetailScreen(
            viewModel = koinViewModel { parametersOf(key.id) },
            onBack = navigator::goBack,
            onLogBrew = { navigator.openPersonal(key, LogBrewKey(key.id), it) },
            onAddBag = { navigator.openPersonal(key, BagFormKey(key.id), it) },
            onLogin = { navigator.open(key, LoginKey()) },
            onEdit = { navigator.open(key, BeanFormKey(key.id)) },
        )
    }
}

private fun EntryProviderScope<NavKey>.bagEntries(navigator: Navigator) {
    entry<BagListKey> {
        WithMainBar(navigator, MainScreen.Bags) {
            BagListScreen(
                BagListActions(
                    onBagClick = { navigator.open(BagListKey, BagDetailKey(it.value)) },
                    onChooseBean = { navigator.showMain(CatalogKey) },
                    onBuyAgain = { navigator.open(BagListKey, BagFormKey(it.value)) },
                    onLogin = { navigator.open(BagListKey, LoginKey()) },
                )
            )
        }
    }
    entry<BagDetailKey> { key ->
        BagDetailScreen(
            viewModel = koinViewModel { parametersOf(key.id) },
            onBack = { navigator.close(key) },
            onLogin = { navigator.open(key, LoginKey()) },
            onBrew = { navigator.open(key, LogBrewKey(it.beanId.value, it.id.value)) },
            onEdit = { navigator.open(key, BagFormKey(it.beanId.value, it.id.value)) },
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
        )
    }
}

private fun EntryProviderScope<NavKey>.brewEntries(navigator: Navigator) {
    entry<LogBrewKey> { key ->
        LogBrewScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onAddGrinder = {
                navigator.open(key, GearFormKey(GearKind.Grinder, it.value, isNew = true))
            },
            onSaved = {
                navigator.close(key)
                // The brew that the timer was for is done.
                (navigator.current as? TimerKey)?.let(navigator::close)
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

private fun EntryProviderScope<NavKey>.gearEntries(navigator: Navigator) {
    entry<GearKey> {
        WithMainBar(navigator, MainScreen.Gear) {
            GearScreen(
                GearActions(
                    onAdd = { navigator.open(GearKey, GearFormKey(it, newId(), isNew = true)) },
                    onOpen = { kind, id ->
                        navigator.open(GearKey, GearFormKey(kind, id, isNew = false))
                    },
                    onLogin = { navigator.open(GearKey, LoginKey()) },
                )
            )
        }
    }
    entry<GearFormKey> { key ->
        GearFormScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onDone = { navigator.close(key) },
            onAddModel = {
                val kind =
                    when (key.kind) {
                        GearKind.Grinder -> CatalogKind.Grinder
                        GearKind.Brewer -> CatalogKind.Brewer
                    }
                navigator.open(key, CatalogFormKey(kind, newId(), isNew = true))
            },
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

package com.spiderbiggen.tazza.presentation.admin

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.AppRoot
import com.spiderbiggen.tazza.presentation.account.AccountScreen
import com.spiderbiggen.tazza.presentation.beanFormEntry
import com.spiderbiggen.tazza.presentation.catalog.CatalogLinks
import com.spiderbiggen.tazza.presentation.catalog.CatalogScreen
import com.spiderbiggen.tazza.presentation.catalogFormEntries
import com.spiderbiggen.tazza.presentation.components.ErrorState
import com.spiderbiggen.tazza.presentation.components.LoadingState
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.WindowWidth
import com.spiderbiggen.tazza.presentation.components.currentWindowWidth
import com.spiderbiggen.tazza.presentation.login.LoginScreen
import com.spiderbiggen.tazza.presentation.navigation.AccountKey
import com.spiderbiggen.tazza.presentation.navigation.AddToCatalogKey
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogKey
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.navigation.navConfiguration
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.admin_only
import com.spiderbiggen.tazza.presentation.resources.log_out
import com.spiderbiggen.tazza.presentation.resources.retry
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Room for three columns. */
private val CATALOG_WIDTH = 1200.dp

/** How much larger everything is in a wide window, which is further away than a phone. */
private const val WIDE_SCALE = 1.25f

/**
 * The tool for admins to manage the shared catalog, made of the screens of the app. Koin must be
 * started as for `App`.
 */
@Composable fun AdminApp() = AppRoot { ScaledToWindow { AdminContent() } }

@Composable
private fun ScaledToWindow(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scale = if (currentWindowWidth() == WindowWidth.Expanded) WIDE_SCALE else 1f
    CompositionLocalProvider(
        LocalDensity provides Density(density.density * scale, density.fontScale),
        content = content,
    )
}

@Composable
private fun AdminContent() {
    val viewModel = koinViewModel<AdminAccessViewModel>()
    val access by viewModel.access.collectAsStateWithLifecycle()
    when (val current = access) {
        is AdminAccess.LoggedOut ->
            LoginScreen(
                onBack = null,
                // The check runs after each login.
                onLoggedIn = {},
                viewModel = koinViewModel(key = "login ${current.attempt}"),
            )
        AdminAccess.Granted -> AdminNavigation(onLoggedOut = viewModel::check)
        else -> AdminRefusal(current, viewModel::check, viewModel::logout)
    }
}

/** What is shown to who cannot use the admin view, or not yet. */
@Composable
private fun AdminRefusal(access: AdminAccess, onRetry: () -> Unit, onLogout: () -> Unit) {
    when (access) {
        is AdminAccess.NotAdmin ->
            MessageState(stringResource(Res.string.admin_only, access.username)) {
                Button(onLogout) { Text(stringResource(Res.string.log_out)) }
            }
        is AdminAccess.Failed ->
            ErrorState(access.message, stringResource(Res.string.retry), onRetry)
        else -> LoadingState()
    }
}

@Composable
private fun AdminNavigation(onLoggedOut: () -> Unit) {
    val backStack = rememberNavBackStack(navConfiguration, CatalogKey)
    val navigator = remember(backStack) { Navigator(backStack) }
    NavDisplay(
        backStack = backStack,
        onBack = navigator::goBack,
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<CatalogKey> { CatalogScreen(catalogLinks(navigator), CATALOG_WIDTH) }
                catalogFormEntries(navigator)
                beanFormEntry(navigator, onSaved = { _, _ -> })
                entry<AccountKey> {
                    AccountScreen(
                        onBack = navigator::goBack,
                        onLogin = { navigator.open(AccountKey, LoginKey()) },
                        onLoggedOut = onLoggedOut,
                    )
                }
                entry<LoginKey> { key ->
                    LoginScreen(
                        onBack = navigator::goBack,
                        onLoggedIn = { navigator.close(key) },
                    )
                }
            },
    )
}

private fun catalogLinks(navigator: Navigator) =
    CatalogLinks(
        onBeanClick = { navigator.open(CatalogKey, BeanFormKey(it.value)) },
        onAdd = { navigator.open(CatalogKey, AddToCatalogKey) },
        onAddBag = null,
        onUnknownBarcode = { barcode, _ ->
            navigator.open(CatalogKey, BeanFormKey(barcode = barcode))
        },
        onAddGear = null,
        onEdit = { kind, id ->
            navigator.open(CatalogKey, CatalogFormKey(kind, id, isNew = false))
        },
        onAccount = { navigator.open(CatalogKey, AccountKey) },
    )

@PreviewLightDark
@Composable
private fun AdminRefusalPreview() {
    TazzaTheme { AdminRefusal(AdminAccess.NotAdmin("anna"), onRetry = {}, onLogout = {}) }
}

package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.beans.AddBeanScreen
import com.spiderbiggen.tazza.presentation.beans.BeanDetailScreen
import com.spiderbiggen.tazza.presentation.beans.BeanListScreen
import com.spiderbiggen.tazza.presentation.brews.LogBrewScreen
import com.spiderbiggen.tazza.presentation.gear.AddGrinderScreen
import com.spiderbiggen.tazza.presentation.login.LoginScreen
import com.spiderbiggen.tazza.presentation.navigation.AddBeanKey
import com.spiderbiggen.tazza.presentation.navigation.AddGrinderKey
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BeanListKey
import com.spiderbiggen.tazza.presentation.navigation.LogBrewKey
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.navConfiguration
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The whole app. Koin must be started with [presentationModule] and the repositories. */
@Composable
fun App() {
    TazzaTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Navigation()
        }
    }
}

@Composable
private fun Navigation() {
    val backStack = rememberNavBackStack(navConfiguration, BeanListKey)
    // The first screen stays, also when back is tapped twice while a screen is closing.
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    // A second tap while a screen is opening must not open another.
    fun open(from: NavKey, to: NavKey) {
        if (backStack.lastOrNull() == from) backStack.add(to)
    }
    NavDisplay(
        backStack = backStack,
        onBack = goBack,
        // Saved state and a view model store per entry, so both end when their screen is popped.
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<BeanListKey> {
                    BeanListScreen(
                        onBeanClick = { open(BeanListKey, BeanDetailKey(it.value)) },
                        onAddBean = { open(BeanListKey, AddBeanKey) },
                        onLoginToAddBean = { open(BeanListKey, LoginKey(AddBeanKey)) },
                    )
                }
                entry<AddBeanKey> {
                    AddBeanScreen(
                        onBack = goBack,
                        onLogin = { open(AddBeanKey, LoginKey()) },
                        onSaved = {
                            // The new bean takes the place of the form, so back leads to the list.
                            if (backStack.lastOrNull() == AddBeanKey) {
                                backStack[backStack.lastIndex] = BeanDetailKey(it.value)
                            }
                        },
                    )
                }
                entry<BeanDetailKey> { key ->
                    BeanDetailScreen(
                        viewModel = koinViewModel { parametersOf(key.id) },
                        onBack = goBack,
                        onLogBrew = { open(key, LogBrewKey(key.id)) },
                        onLoginToLogBrew = { open(key, LoginKey(LogBrewKey(key.id))) },
                        onLogin = { open(key, LoginKey()) },
                    )
                }
                entry<LogBrewKey> { key ->
                    LogBrewScreen(
                        viewModel = koinViewModel { parametersOf(key.beanId) },
                        onBack = goBack,
                        onLogin = { open(key, LoginKey()) },
                        onAddGrinder = { open(key, AddGrinderKey(it.value)) },
                        onSaved = { if (backStack.lastOrNull() == key) goBack() },
                    )
                }
                entry<AddGrinderKey> { key ->
                    AddGrinderScreen(
                        viewModel = koinViewModel { parametersOf(key.id) },
                        onBack = goBack,
                        onLogin = { open(key, LoginKey()) },
                        onSaved = { if (backStack.lastOrNull() == key) goBack() },
                    )
                }
                entry<LoginKey> { key ->
                    LoginScreen(
                        onBack = goBack,
                        onLoggedIn = {
                            if (backStack.lastOrNull() == key) {
                                goBack()
                                key.continueTo?.let(backStack::add)
                            }
                        },
                    )
                }
            },
    )
}

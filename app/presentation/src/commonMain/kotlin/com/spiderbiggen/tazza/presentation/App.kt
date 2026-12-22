package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.beans.BeanDetailScreen
import com.spiderbiggen.tazza.presentation.beans.BeanListScreen
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.BeanListKey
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
                        onBeanClick = { id ->
                            // A second tap while the detail is opening must not open another.
                            if (backStack.lastOrNull() == BeanListKey) {
                                backStack.add(BeanDetailKey(id.value))
                            }
                        }
                    )
                }
                entry<BeanDetailKey> { key ->
                    BeanDetailScreen(
                        viewModel = koinViewModel { parametersOf(key.id) },
                        onBack = goBack,
                    )
                }
            },
    )
}

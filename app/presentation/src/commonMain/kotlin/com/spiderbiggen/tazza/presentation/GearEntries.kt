package com.spiderbiggen.tazza.presentation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.gear.GearActions
import com.spiderbiggen.tazza.presentation.gear.GearFormScreen
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.gear.GearScreen
import com.spiderbiggen.tazza.presentation.gear.GrindSettingsScreen
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.navigation.GearKey
import com.spiderbiggen.tazza.presentation.navigation.GrindSettingsKey
import com.spiderbiggen.tazza.presentation.navigation.LoginKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.navigation.mainScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The screens about the user's own gear. */
internal fun EntryProviderScope<NavKey>.gearEntries(navigator: Navigator) {
    entry<GearKey>(metadata = mainScreen()) {
        WithMainBar(navigator, MainScreen.Gear) {
            GearScreen(
                GearActions(
                    onAdd = { navigator.open(GearKey, GearFormKey(it, newId(), isNew = true)) },
                    onOpen = { kind, id ->
                        navigator.open(GearKey, GearFormKey(kind, id, isNew = false))
                    },
                    onSettings = { navigator.open(GearKey, GrindSettingsKey(it.value)) },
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
    entry<GrindSettingsKey> { key ->
        GrindSettingsScreen(
            viewModel = koinViewModel { parametersOf(key) },
            onBack = navigator::goBack,
            onLogin = { navigator.open(key, LoginKey()) },
            onDone = { navigator.close(key) },
        )
    }
}

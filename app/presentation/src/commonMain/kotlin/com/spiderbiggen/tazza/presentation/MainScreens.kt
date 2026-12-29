package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.navigation3.runtime.NavKey
import com.spiderbiggen.tazza.design.components.NavigationIcon
import com.spiderbiggen.tazza.design.components.TazzaNavigationBar
import com.spiderbiggen.tazza.design.components.TazzaNavigationItem
import com.spiderbiggen.tazza.design.components.TazzaNavigationRail
import com.spiderbiggen.tazza.design.components.TazzaNavigationRailItem
import com.spiderbiggen.tazza.presentation.components.WindowWidth
import com.spiderbiggen.tazza.presentation.components.currentWindowWidth
import com.spiderbiggen.tazza.presentation.navigation.BagListKey
import com.spiderbiggen.tazza.presentation.navigation.CatalogKey
import com.spiderbiggen.tazza.presentation.navigation.GearKey
import com.spiderbiggen.tazza.presentation.navigation.HomeKey
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import com.spiderbiggen.tazza.presentation.offline.OfflineNotice
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.catalog_title
import com.spiderbiggen.tazza.presentation.resources.main_bags
import com.spiderbiggen.tazza.presentation.resources.main_gear
import com.spiderbiggen.tazza.presentation.resources.main_home
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The screens in the bar or rail. The app starts on the first. */
internal enum class MainScreen(
    val key: NavKey,
    val icon: NavigationIcon,
    val label: StringResource,
) {
    Home(HomeKey, NavigationIcon.Home, Res.string.main_home),
    Bags(BagListKey, NavigationIcon.Bag, Res.string.main_bags),
    Catalog(CatalogKey, NavigationIcon.Catalog, Res.string.catalog_title),
    Gear(GearKey, NavigationIcon.Gear, Res.string.main_gear),
}

/**
 * A main [screen] with the bar below it, or the rail beside it in a wider window. They are part of
 * the screen, so a list keeps its size, and with it its place, while another screen moves over it.
 * Between main screens only the content moves.
 */
@Composable
internal fun WithMainBar(
    navigator: Navigator,
    screen: MainScreen,
    content: @Composable () -> Unit,
) {
    if (currentWindowWidth() == WindowWidth.Compact) {
        AboveBar(navigator, screen, content)
    } else {
        Row {
            MainRail(navigator, screen)
            val rail = NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start)
            Column(Modifier.consumeWindowInsets(rail)) {
                Box(Modifier.weight(1f).clipToBounds()) {
                    Box(Modifier.mainMotion(navigator, screen, isVertical = true)) { content() }
                }
                OfflineNotice()
            }
        }
    }
}

/** The chosen screen, also in the bar of the one that still moves out. */
private fun Navigator.marked(screen: MainScreen): MainScreen =
    MainScreen.entries.find { it.key == shown } ?: screen

@Composable
private fun AboveBar(navigator: Navigator, screen: MainScreen, content: @Composable () -> Unit) {
    val marked = navigator.marked(screen)
    Scaffold(
        bottomBar = {
            Column {
                OfflineNotice()
                TazzaNavigationBar {
                    MainScreen.entries.forEach {
                        TazzaNavigationItem(
                            selected = it == marked,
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
        // The other screen is visible beside this one while they move.
        containerColor = Color.Transparent,
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).clipToBounds()) {
            Box(Modifier.mainMotion(navigator, screen, isVertical = false)) { content() }
        }
    }
}

@Composable
private fun MainRail(navigator: Navigator, screen: MainScreen) {
    val marked = navigator.marked(screen)
    TazzaNavigationRail {
        MainScreen.entries.forEach {
            TazzaNavigationRailItem(
                selected = it == marked,
                onClick = { navigator.showMain(it.key) },
                icon = it.icon,
                label = stringResource(it.label),
            )
        }
    }
}

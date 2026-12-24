package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_bag
import com.spiderbiggen.tazza.design.resources.ic_gear
import com.spiderbiggen.tazza.design.resources.ic_home
import com.spiderbiggen.tazza.design.resources.ic_search
import org.jetbrains.compose.resources.painterResource

/** Icon of a main screen in the [TazzaNavigationBar] or [TazzaNavigationRail]. */
enum class NavigationIcon {
    Home,
    Bag,
    Catalog,
    Gear,
}

/** Bar at the bottom with a [TazzaNavigationItem] for each main screen. */
@Composable
fun TazzaNavigationBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    NavigationBar(
        modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        content = content,
    )
}

/** One main screen. [selected]: the icon is on solid crema. */
@Composable
fun RowScope.TazzaNavigationItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: NavigationIcon,
    label: String,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(painterResource(icon.drawable), contentDescription = null) },
        label = { Text(label) },
        colors =
            NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.primary,
            ),
    )
}

/** The [TazzaNavigationBar] for a wider window, at its side. */
@Composable
fun TazzaNavigationRail(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationRail(
        modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        content = content,
    )
}

/** One main screen in the [TazzaNavigationRail], marked like a [TazzaNavigationItem]. */
@Composable
fun TazzaNavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: NavigationIcon,
    label: String,
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(painterResource(icon.drawable), contentDescription = null) },
        label = { Text(label) },
        colors =
            NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.primary,
            ),
    )
}

private val NavigationIcon.drawable
    get() =
        when (this) {
            NavigationIcon.Home -> Res.drawable.ic_home
            NavigationIcon.Bag -> Res.drawable.ic_bag
            NavigationIcon.Catalog -> Res.drawable.ic_search
            NavigationIcon.Gear -> Res.drawable.ic_gear
        }

@PreviewLightDark
@Composable
private fun TazzaNavigationBarPreview() {
    PreviewSurface {
        TazzaNavigationBar {
            TazzaNavigationItem(true, {}, NavigationIcon.Home, "Home")
            TazzaNavigationItem(false, {}, NavigationIcon.Bag, "Bags")
            TazzaNavigationItem(false, {}, NavigationIcon.Catalog, "Beans")
            TazzaNavigationItem(false, {}, NavigationIcon.Gear, "Gear")
        }
    }
}

@PreviewLightDark
@Composable
private fun TazzaNavigationRailPreview() {
    PreviewSurface {
        TazzaNavigationRail {
            TazzaNavigationRailItem(true, {}, NavigationIcon.Home, "Home")
            TazzaNavigationRailItem(false, {}, NavigationIcon.Bag, "Bags")
            TazzaNavigationRailItem(false, {}, NavigationIcon.Catalog, "Catalog")
            TazzaNavigationRailItem(false, {}, NavigationIcon.Gear, "Gear")
        }
    }
}

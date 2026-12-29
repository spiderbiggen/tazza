package com.spiderbiggen.tazza.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.spiderbiggen.tazza.presentation.MainScreen
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.mainMotion
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A main [screen] that is a list, with a [placeholder] for its detail. */
private data class ListScreen(val screen: MainScreen, val placeholder: StringResource)

private object ListPane : NavMetadataKey<ListScreen>

private object DetailPane : NavMetadataKey<NavKey>

/**
 * For a main [screen] with a list that has its details next to it. [placeholder] is there until one
 * is chosen.
 */
internal fun listPane(screen: MainScreen, placeholder: StringResource) =
    mainScreen() + metadata { put(ListPane, ListScreen(screen, placeholder)) }

/** For the screen with this [key], the detail of what is chosen in the list below it. */
internal fun detailPane(key: NavKey) = metadata { put(DetailPane, key) }

/** True when this screen is the detail of something in [list]. */
internal fun NavKey?.isDetailOf(list: NavKey?): Boolean =
    when (this) {
        is BeanDetailKey -> list == CatalogKey
        is BagDetailKey -> list == BagListKey
        else -> false
    }

/** Shows a list and the detail on top of it next to each other. Only for windows with room. */
internal class TwoPaneSceneStrategy(private val navigator: Navigator) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(
        entries: List<NavEntry<NavKey>>
    ): Scene<NavKey>? {
        val detail = entries.lastOrNull()?.takeIf { DetailPane in it.metadata }
        val list = if (detail == null) entries.lastOrNull() else entries.getOrNull(entries.size - 2)
        val listScreen = list?.metadata?.get(ListPane) ?: return null
        return TwoPaneScene(navigator, list, detail, listScreen, entries.dropLast(1))
    }
}

private data class TwoPaneScene(
    val navigator: Navigator,
    val list: NavEntry<NavKey>,
    val detail: NavEntry<NavKey>?,
    val listScreen: ListScreen,
    override val previousEntries: List<NavEntry<NavKey>>,
) : Scene<NavKey> {
    /** Of the list only, so it stays where it is when something else is chosen. */
    override val key: Any = list.contentKey

    override val entries = listOfNotNull(list, detail)

    /** Of the main screen, which this is, and not of the detail. */
    override val metadata = list.metadata

    override val content: @Composable () -> Unit = {
        val insets = ScaffoldDefaults.contentWindowInsets
        Row {
            Box(
                Modifier.width(LIST_WIDTH).consumeWindowInsets(insets.only(WindowInsetsSides.End))
            ) {
                CompositionLocalProvider(
                    LocalShownDetail provides detail?.metadata?.get(DetailPane)
                ) {
                    list.Content()
                }
            }
            // The list moves by itself, because its rail stays in place.
            Row(Modifier.mainMotion(navigator, listScreen.screen, isVertical = true)) {
                VerticalDivider(Modifier.fillMaxHeight())
                Box(Modifier.weight(1f).consumeWindowInsets(insets.only(WindowInsetsSides.Start))) {
                    if (detail == null) MessageState(stringResource(listScreen.placeholder))
                    else key(detail.contentKey) { detail.Content() }
                }
            }
        }
    }
}

/** With the rail. What is left is as wide as a phone. */
private val LIST_WIDTH = 440.dp

/** The detail that is shown next to the list, if any. */
private val LocalShownDetail = compositionLocalOf<NavKey?> { null }

/** Marks the row that leads to [detail] while that is shown next to the list. */
@Composable
internal fun Modifier.markShown(detail: NavKey): Modifier =
    if (LocalShownDetail.current == detail) {
        background(MaterialTheme.colorScheme.surfaceContainerLow).semantics { selected = true }
    } else {
        this
    }

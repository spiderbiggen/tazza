package com.spiderbiggen.tazza.presentation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventTransitionState.InProgress
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.spiderbiggen.tazza.presentation.navigation.Navigator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The side of [other] that this screen is on: -1 when it is earlier in the bar, 1 when it is later,
 * and 0 when [other] is not in the bar, so nothing has to move.
 */
internal fun MainScreen.sideOf(other: NavKey?): Int {
    val otherScreen = MainScreen.entries.find { it.key == other } ?: return 0
    return compareTo(otherScreen).coerceIn(-1, 1)
}

/**
 * Moves the content of a main [screen] in from its side of the bar and out to it again, while the
 * screen itself stays in place with its bar. During the back gesture it is where the finger is.
 */
@Composable
internal fun Modifier.mainMotion(
    navigator: Navigator,
    screen: MainScreen,
    isVertical: Boolean,
): Modifier {
    val transition = LocalNavAnimatedContentScope.current.transition
    val gesture = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val isGesture by
        remember(gesture) { gesture?.progress()?.map { it != null } ?: flowOf(false) }
            .collectAsState(false)
    val side = screen.sideOf(navigator.otherSideOf(screen.key, isGesture)).toFloat()
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    // Only keeps both screens until they have moved: it cannot start from where the finger was.
    transition.animateFloat({ spring }, "main screen") {
        if (it == EnterExitState.Visible) 0f else side
    }
    val shift = remember {
        Animatable(if (transition.currentState == EnterExitState.Visible) 0f else side)
    }
    val end = if (transition.targetState == EnterExitState.Visible) 0f else side
    LaunchedEffect(isGesture, side, end) {
        if (isGesture) {
            val start = if (navigator.shown == screen.key) 0f else side
            val stop = side - start
            gesture?.progress()?.filterNotNull()?.collect { shift.snapTo(lerp(start, stop, it)) }
        } else {
            shift.animateTo(end, spring)
        }
    }
    return graphicsLayer {
        if (isVertical) translationY = shift.value * size.height
        else translationX = shift.value * size.width
    }
}

/** How far the back gesture is, and null without one. */
private fun NavigationEventDispatcher.progress(): Flow<Float?> = transitionState.map {
    (it as? InProgress)?.latestEvent?.progress
}

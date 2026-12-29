package com.spiderbiggen.tazza.presentation.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.ui.NavDisplay

/** For the back gesture, of which the progress is the finger of the user. */
private const val GESTURE_MS = 300

/** The part of its width that the screen below moves. */
private const val PARALLAX = 4

/** A screen that opens moves in from the right, over the one it came from. */
internal fun slideOpen(spec: FiniteAnimationSpec<IntOffset>): ContentTransform =
    slideInHorizontally(spec) { it } togetherWith slideOutHorizontally(spec) { -it / PARALLAX }

/** A screen that closes moves out to the right again. */
internal fun slideClosed(spec: FiniteAnimationSpec<IntOffset>): ContentTransform =
    slideInHorizontally(spec) { -it / PARALLAX } togetherWith slideOutHorizontally(spec) { it }

/** Like [slideClosed], but as far as the finger of the user is. */
internal fun slideWithGesture(): ContentTransform =
    slideClosed(tween(GESTURE_MS, easing = LinearEasing))

/** For a main screen: it moves its own content, see [mainMotion], so its bar can stay in place. */
internal fun mainScreen(): Map<String, Any> =
    NavDisplay.transitionSpec { atOnce() } +
        NavDisplay.popTransitionSpec { atOnce() } +
        NavDisplay.predictivePopTransitionSpec { atOnce() }

private fun atOnce() = EnterTransition.None togetherWith ExitTransition.None

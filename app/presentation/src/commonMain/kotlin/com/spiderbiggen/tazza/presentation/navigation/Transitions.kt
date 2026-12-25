package com.spiderbiggen.tazza.presentation.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.ui.NavDisplay

private const val SLIDE_MS = 300

/** The part of its width that the screen below moves. */
private const val PARALLAX = 4

/** A screen that opens moves in from the right, over the one it came from. */
internal fun slideOpen(): ContentTransform =
    slideInHorizontally(tween(SLIDE_MS)) { it } togetherWith
        slideOutHorizontally(tween(SLIDE_MS)) { -it / PARALLAX }

/** A screen that closes moves out to the right again. */
internal fun slideClosed(): ContentTransform = slideClosed(FastOutSlowInEasing)

/** Like [slideClosed], but as far as the finger of the user is. */
internal fun slideWithGesture(): ContentTransform = slideClosed(LinearEasing)

private fun slideClosed(easing: Easing): ContentTransform =
    slideInHorizontally(tween(SLIDE_MS, easing = easing)) { -it / PARALLAX } togetherWith
        slideOutHorizontally(tween(SLIDE_MS, easing = easing)) { it }

/** For a main screen: choosing another one shows it at once. The back gesture still moves it. */
internal fun mainScreen(): Map<String, Any> =
    NavDisplay.transitionSpec { atOnce() } + NavDisplay.popTransitionSpec { atOnce() }

private fun atOnce() = EnterTransition.None togetherWith ExitTransition.None

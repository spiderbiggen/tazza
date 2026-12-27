package com.spiderbiggen.tazza.presentation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performClick
import java.util.concurrent.TimeUnit
import org.robolectric.shadows.ShadowLooper

/**
 * Clicks and lets [STOP_TIMEOUT_MILLIS] pass, as it does for a user while the screens change. A
 * screen that was left has then stopped collecting, so it loads again on the way back.
 */
internal fun SemanticsNodeInteraction.click() {
    performClick()
    // Runs what the click started first, so that the time counts from when the screen is gone.
    ShadowLooper.idleMainLooper()
    ShadowLooper.idleMainLooper(STOP_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
}

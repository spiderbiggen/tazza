package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.usecases.GrinderStart

/**
 * The setting to suggest for the chosen [grinder], or null when it is the last used one or already
 * filled in.
 */
internal fun LogBrewForm.suggestedGrind(grinder: GrinderStart): GrindSetting? =
    grinder.nudge
        ?.takeIf { it.suggested != it.last }
        ?.suggested
        ?.takeUnless { main.shows(it.main) && fine.shows(it.fine) }

private fun String.shows(value: Double?): Boolean =
    parseNumber(this) == value?.let(::formatNumber)?.let(::parseNumber)

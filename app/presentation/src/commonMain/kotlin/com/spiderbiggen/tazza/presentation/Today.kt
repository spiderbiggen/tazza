package com.spiderbiggen.tazza.presentation

import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime

/** The current day where the user is. */
internal fun today(timeZone: TimeZone = TimeZoneContext.System.currentTimeZone()): LocalDate =
    Clock.System.now().toLocalDateTime(timeZone).date

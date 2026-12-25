package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.brew_dose
import com.spiderbiggen.tazza.presentation.resources.brew_grind
import com.spiderbiggen.tazza.presentation.resources.brew_temperature
import com.spiderbiggen.tazza.presentation.resources.brew_time
import com.spiderbiggen.tazza.presentation.resources.brew_water
import com.spiderbiggen.tazza.presentation.resources.brew_yield
import com.spiderbiggen.tazza.presentation.resources.rating_balanced
import com.spiderbiggen.tazza.presentation.resources.rating_bitter
import com.spiderbiggen.tazza.presentation.resources.rating_sour
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** Name of the rating, for example "Sour". */
@Composable
internal fun BrewRating.label(): String =
    stringResource(
        when (this) {
            BrewRating.Sour -> Res.string.rating_sour
            BrewRating.Balanced -> Res.string.rating_balanced
            BrewRating.Bitter -> Res.string.rating_bitter
        }
    )

/** The setting of one or both dials, for example "14" or "4 / 7.5". */
internal fun GrindSetting.label(): String =
    listOfNotNull(main, fine).joinToString(" / ", transform = ::formatNumber)

/** How long it took, for example "28 s" or "2:45". */
@Composable
internal fun Brew.timeText(): String? = timeS?.let {
    if (it < MINUTE) stringResource(Res.string.brew_time, formatNumber(it)) else formatDuration(it)
}

/**
 * What was logged on one line, for example "Espresso · Grind 14 · 18 g in · 36 g out · 28 s ·
 * Sour".
 */
@Composable
internal fun Brew.summary(methodName: String?): String =
    listOfNotNull(
            methodName,
            stringResource(Res.string.brew_grind, grind.label()),
            stringResource(Res.string.brew_dose, formatNumber(doseG)),
            yieldG?.let { stringResource(Res.string.brew_yield, formatNumber(it)) },
            waterG?.let { stringResource(Res.string.brew_water, formatNumber(it)) },
            waterTempC?.let { stringResource(Res.string.brew_temperature, formatNumber(it)) },
            timeText(),
            rating?.label(),
        )
        .joinToString(" \u00B7 ")

private val DATE = LocalDate.Format {
    day(Padding.NONE)
    char(' ')
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    year()
}

private val DATE_AND_TIME = LocalDateTime.Format {
    date(DATE)
    chars(", ")
    hour()
    char(':')
    minute()
}

/** The moment in [timeZone], for example "22 Dec 2026, 09:15". */
internal fun Instant.toDateText(
    timeZone: TimeZone = TimeZoneContext.System.currentTimeZone()
): String = DATE_AND_TIME.format(toLocalDateTime(timeZone))

/** The day, for example "22 Dec 2026". */
internal fun LocalDate.toDateText(): String = DATE.format(this)

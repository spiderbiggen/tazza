package com.spiderbiggen.tazza.presentation.brews

import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val DECIMAL = Regex("""\d+([.,]\d*)?|[.,]\d+""")

/** Reads a typed number with a point or a comma, or null when it is not one. */
internal fun parseNumber(text: String): Double? =
    text.trim().takeIf(DECIMAL::matches)?.replace(',', '.')?.toDoubleOrNull()

/** Like [parseNumber], for amounts, which are above zero. */
internal fun parseAmount(text: String): Double? = parseNumber(text)?.takeIf { it > 0 }

/** Writes a number that is not negative with at most two decimals, and none when it is whole. */
internal fun formatNumber(value: Double): String {
    val hundredths = (value * HUNDRED).roundToLong()
    val decimals = (hundredths % HUNDRED).toString().padStart(2, '0').trimEnd('0')
    val whole = (hundredths / HUNDRED).toString()
    return if (decimals.isEmpty()) whole else "$whole.$decimals"
}

/** The ratio of [dose] to [yield] with one decimal, for example "1:2.0". */
internal fun formatRatio(dose: Double, yield: Double): String {
    val tenths = (yield / dose * TEN).roundToLong()
    return "1:${tenths / TEN}.${tenths % TEN}"
}

private const val HUNDRED = 100
private const val TEN = 10

/** Writes [seconds] as minutes and seconds, for example "2:45". */
internal fun formatDuration(seconds: Double): String {
    val whole = seconds.roundToInt()
    return "${whole / MINUTE}:${(whole % MINUTE).toString().padStart(2, '0')}"
}

internal const val MINUTE = 60

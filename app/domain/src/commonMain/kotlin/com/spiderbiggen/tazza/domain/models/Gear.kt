package com.spiderbiggen.tazza.domain.models

import kotlin.time.Instant

/** The settings a grinder dial has, from [min] up to and including [max]. */
data class DialRange(val min: Double, val max: Double, val step: Double) {
    operator fun contains(value: Double): Boolean = value in min..max

    /** The setting one step up from [value], inside this range. */
    fun stepUp(value: Double): Double = (value + step).coerceIn(min, max)

    /** The setting one step down from [value], inside this range. */
    fun stepDown(value: Double): Double = (value - step).coerceIn(min, max)
}

/** Which way a grinder's dials turn to grind finer. */
enum class FinerIs {
    Lower,
    Higher,
}

/**
 * A grinder model in the shared catalog. [fine] is set when it has a second, fine dial. [finerIs]
 * goes for both dials. [aliases] are other names the same machine is sold under.
 */
data class GrinderModel(
    val id: GrinderModelId,
    val brand: String,
    val name: String,
    val finerIs: FinerIs,
    val main: DialRange,
    val fine: DialRange?,
    val aliases: List<String> = emptyList(),
)

/**
 * A grinder the user owns. Settings from before [calibratedAt] mean something else than later ones.
 */
data class UserGrinder(
    val id: UserGrinderId,
    val modelId: GrinderModelId,
    val nickname: String?,
    val calibratedAt: Instant?,
    val notes: String? = null,
)

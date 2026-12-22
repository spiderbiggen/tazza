package com.spiderbiggen.tazza.domain.models

import kotlin.time.Instant

/** The settings a grinder dial has, from [min] up to and including [max]. */
data class DialRange(val min: Double, val max: Double, val step: Double) {
    operator fun contains(value: Double): Boolean = value in min..max
}

/** A grinder model in the shared catalog. [fine] is set when it has a second, fine dial. */
data class GrinderModel(
    val id: GrinderModelId,
    val brand: String,
    val name: String,
    val main: DialRange,
    val fine: DialRange?,
)

/**
 * A grinder the user owns. Settings from before [calibratedAt] mean something else than later ones.
 */
data class UserGrinder(
    val id: UserGrinderId,
    val modelId: GrinderModelId,
    val nickname: String?,
    val calibratedAt: Instant?,
)

package com.spiderbiggen.tazza.domain.models

import kotlin.math.roundToInt
import kotlin.time.Instant

/** The settings a grinder dial has, from [min] up to and including [max]. */
data class DialRange(val min: Double, val max: Double, val step: Double) {
    operator fun contains(value: Double): Boolean = value in min..max

    /** The setting one step up from [value], inside this range. */
    fun stepUp(value: Double): Double = (value + step).coerceIn(min, max)

    /** The middle of [from] and [to] on a step of the dial, inside this range. */
    fun middle(from: Double = min, to: Double = max): Double {
        val steps = (((from + to) / 2 - min) / step).roundToInt()
        return (min + steps * step).coerceIn(min, max)
    }

    /** The setting one step down from [value], inside this range. */
    fun stepDown(value: Double): Double = (value - step).coerceIn(min, max)
}

/** Which way a grinder's dials turn to grind finer. */
enum class FinerIs {
    Lower,
    Higher,
}

/** How a grinder is set: one numbered dial, clicks, or a coarse and a fine dial. */
enum class GrinderScale {
    Single,
    Clicks,
    CoarseFine,
}

/**
 * A grinder model in the shared catalog. [fine] is set when it has a second, fine dial, so when its
 * [scale] is [GrinderScale.CoarseFine]. [finerIs] goes for both dials. [aliases] are other names
 * the same machine is sold under. [createdBy] is null for a built-in model.
 */
data class GrinderModel(
    val id: GrinderModelId,
    val brand: String,
    val name: String,
    val finerIs: FinerIs,
    val main: DialRange,
    val fine: DialRange?,
    val aliases: List<String> = emptyList(),
    val scale: GrinderScale = if (fine == null) GrinderScale.Single else GrinderScale.CoarseFine,
    val burrTag: String? = null,
    val createdBy: UserId? = null,
) {
    val fullName: String
        get() = "$brand $name"
}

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

/** Whether the temperature a brewer brews at is known. */
enum class TempControl {
    /** Nobody knows it. */
    None,
    /** It has one setting. */
    Fixed,
    /** The user chooses it, on the brewer or with a kettle. */
    Adjustable,
}

/**
 * A brewer model in the shared catalog. [category] is the kind of methods it is for. [aliases] are
 * other names the same brewer is sold under.
 */
data class BrewerModel(
    val id: BrewerModelId,
    val brand: String,
    val name: String,
    val category: MethodCategory,
    val tempControl: TempControl,
    val aliases: List<String> = emptyList(),
    val notes: String? = null,
    val createdBy: UserId? = null,
) {
    val fullName: String
        get() = "$brand $name"
}

/** A brewer the user owns. */
data class UserBrewer(
    val id: UserBrewerId,
    val modelId: BrewerModelId,
    val nickname: String? = null,
    val notes: String? = null,
)

/** One of the user's grinders with its [model]. */
data class OwnGrinder(val grinder: UserGrinder, val model: GrinderModel) {
    /** What the user calls it, or else its model. */
    val name: String
        get() = grinder.nickname ?: model.fullName
}

/** One of the user's brewers with its [model]. */
data class OwnBrewer(val brewer: UserBrewer, val model: BrewerModel) {
    /** What the user calls it, or else its model. */
    val name: String
        get() = brewer.nickname ?: model.fullName
}

/** Everything the user brews with. */
data class Gear(val grinders: List<OwnGrinder>, val brewers: List<OwnBrewer>)

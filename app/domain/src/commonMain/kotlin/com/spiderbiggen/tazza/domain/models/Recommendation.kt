package com.spiderbiggen.tazza.domain.models

import kotlinx.datetime.LocalDate

/**
 * How to brew the coffee from [bag] with [method]. [grinder] and [brewer] are null when the user
 * has none, and [grind] when nothing is known to start from. [waterTempC] is null when the recipe
 * has none or the brewer does not tell its own.
 */
data class Recommendation(
    val bag: BagOverview,
    val method: Method,
    val recipe: Recipe?,
    val waterTempC: Double?,
    val grinder: OwnGrinder?,
    val grind: StartingGrind?,
    val brewer: OwnBrewer? = null,
) {
    /** How the coffee is [today] for the recipe, when the roast date is known. */
    fun freshness(today: LocalDate): RestStatus? =
        bag.bag.roastedOn?.let {
            RestStatus.of(it, today, recipe?.restDays ?: RestStatus.PEAK_DAYS)
        }
}

/** Where a [StartingGrind] comes from, the best first. */
enum class GrindSource {
    LastBrew,
    Reference,
    RecipeRange,
}

/**
 * The [setting] to start with and its [source]. [nudge] tells how it was changed from the last
 * brew, when that was rated.
 */
data class StartingGrind(
    val setting: GrindSetting,
    val source: GrindSource,
    val nudge: GrindNudge? = null,
)

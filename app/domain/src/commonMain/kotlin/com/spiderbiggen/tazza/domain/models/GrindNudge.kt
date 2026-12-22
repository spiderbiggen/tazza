package com.spiderbiggen.tazza.domain.models

/**
 * The grind setting to try next, worked out from the [last] one and how that brew was rated. After
 * a balanced brew, [suggested] is the same as [last].
 */
data class GrindNudge(
    val last: GrindSetting,
    val rating: BrewRating,
    val suggested: GrindSetting,
) {
    /** True when the rating asks for a change, but the dial cannot go further that way. */
    val isAtEnd: Boolean
        get() = rating != BrewRating.Balanced && suggested == last
}

package com.spiderbiggen.tazza.domain.models

import kotlin.time.Instant

/** Groups brew methods that work alike. */
enum class MethodCategory {
    Espresso,
    Filter,
    Immersion,
    Other,
}

/** A brew method, built in or the user's own. */
data class Method(val id: MethodId, val name: String, val category: MethodCategory)

/** A grinder setting. [fine] is set exactly for grinders with a fine dial. */
data class GrindSetting(val main: Double, val fine: Double? = null)

/** How a brew tasted. */
enum class BrewRating {
    Sour,
    Balanced,
    Bitter,
}

/**
 * A brew the user made. [doseG] is the coffee that went in and [yieldG] the drink that came out, in
 * grams. [waterG] is the water for methods other than espresso. [score] is from 1 to 5. [bagId] is
 * the bag the coffee came from, when that is known, and [recipeId] the recipe the user started
 * from.
 */
data class Brew(
    val id: BrewId,
    val brewedAt: Instant,
    val beanId: BeanId,
    val grinderId: UserGrinderId,
    val methodId: MethodId,
    val grind: GrindSetting,
    val doseG: Double,
    val yieldG: Double? = null,
    val timeS: Double? = null,
    val rating: BrewRating? = null,
    val score: Int? = null,
    val tasteTags: List<String> = emptyList(),
    val notes: String? = null,
    val bagId: BagId? = null,
    val waterG: Double? = null,
    val waterTempC: Double? = null,
    val brewerId: UserBrewerId? = null,
    val recipeId: RecipeId? = null,
)

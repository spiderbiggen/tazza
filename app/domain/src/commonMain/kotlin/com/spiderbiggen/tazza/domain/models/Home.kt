package com.spiderbiggen.tazza.domain.models

/**
 * All that is needed to say what to brew and how, see `recommend`. [bags] are the open ones,
 * [methods] the built-in ones and then the user's own, and [brews] all of the user's, newest first.
 */
data class Home(
    val bags: List<BagOverview>,
    val methods: List<Method>,
    val gear: Gear,
    val recent: List<RecentBrew> = emptyList(),
    val brews: List<Brew> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val references: Map<UserGrinderId, List<GrindReference>> = emptyMap(),
)

package com.spiderbiggen.tazza.domain.models

/**
 * Everything in the shared catalog, in the order the API returns it. [isIncomplete] is true when
 * the roasters, grinders or brewers could not be loaded, which are then empty.
 */
data class Catalog(
    val beans: List<BeanWithRoaster> = emptyList(),
    val roasters: List<Roaster> = emptyList(),
    val grinders: List<GrinderModel> = emptyList(),
    val brewers: List<BrewerModel> = emptyList(),
    val flavorTags: List<FlavorTag> = emptyList(),
    val isIncomplete: Boolean = false,
)

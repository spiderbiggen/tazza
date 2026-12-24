package com.spiderbiggen.tazza.domain.models

/** A coffee roaster in the shared catalog, added by [createdBy]. */
data class Roaster(
    val id: RoasterId,
    val name: String,
    val country: String?,
    val website: String?,
    val createdBy: UserId? = null,
    val logo: ImageId? = null,
)

/**
 * A coffee bean in the shared catalog, added by [createdBy]. When the stored roast level is not a
 * known one, [roastLevel] is null and [otherRoastLevel] has its text.
 */
data class Bean(
    val id: BeanId,
    val roasterId: RoasterId?,
    val name: String,
    val originCountry: String?,
    val process: String?,
    val variety: String?,
    val roastLevel: RoastLevel?,
    val flavorNotes: List<String>,
    val flavorTags: List<FlavorTagId>,
    val isBlend: Boolean,
    val barcode: String?,
    val otherRoastLevel: String? = null,
    val createdBy: UserId? = null,
    val photo: ImageId? = null,
)

/** A tasting-note category beans can be tagged with. */
data class FlavorTag(val id: FlavorTagId, val name: String)

/** Narrows a bean list; every field that is set must match, and [flavorTags] match on any one. */
data class BeanFilter(
    val barcode: String? = null,
    val roastLevel: RoastLevel? = null,
    val originCountry: String? = null,
    val process: String? = null,
    val flavorTags: Set<FlavorTagId> = emptySet(),
)

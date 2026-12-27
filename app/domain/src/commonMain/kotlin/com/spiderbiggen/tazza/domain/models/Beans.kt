package com.spiderbiggen.tazza.domain.models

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

/** A [bean] with the name of its roaster, or null when it has none or the name is not known. */
data class BeanWithRoaster(val bean: Bean, val roasterName: String?)

/**
 * A [bean] with the names its ids refer to. [roasterName] is null when there is no roaster or its
 * name is not known, and [flavorTagNames] leaves out tags whose name is not known.
 */
data class BeanDetail(val bean: Bean, val roasterName: String?, val flavorTagNames: List<String>)

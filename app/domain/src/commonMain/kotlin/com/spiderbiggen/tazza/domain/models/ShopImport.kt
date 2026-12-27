package com.spiderbiggen.tazza.domain.models

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline @Serializable value class ShopImportId(val value: String)

/**
 * What a shop sells, before anything of it is in the catalog. [hasRoaster] is true when the catalog
 * has a roaster with this [roasterName]. The shop has more products when it is not [isComplete].
 */
data class ShopImport(
    val id: ShopImportId,
    val roasterName: String,
    val hasRoaster: Boolean,
    val products: List<ShopProduct>,
    val isComplete: Boolean,
)

/**
 * A product of a shop, as the [bean] that it becomes. It may be something else when it is not
 * [isCoffee]. [isInCatalog] is true when the roaster has a bean with this name.
 */
data class ShopProduct(val bean: Bean, val isCoffee: Boolean, val isInCatalog: Boolean)

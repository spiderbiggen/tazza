package com.spiderbiggen.tazza.presentation.catalog

import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.presentation.PersistentSetSerializer
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable

/** What the catalog shows. */
@Serializable
internal enum class CatalogType {
    All,
    Beans,
    Roasters,
    Grinders,
    Brewers,
}

/** The roast levels to filter on. Roasters do not agree on five levels, so these are wider. */
@Serializable
internal enum class RoastGroup(val levels: Set<RoastLevel>) {
    Light(setOf(RoastLevel.Light, RoastLevel.MediumLight)),
    Medium(setOf(RoastLevel.Medium)),
    Dark(setOf(RoastLevel.MediumDark, RoastLevel.Dark)),
}

/** An origin to filter on: a [country], or a blend when that is null. */
@Serializable internal data class BeanOrigin(val country: String?)

/**
 * What the user searches for and filters on. The filters after [type] are only for beans, and count
 * while [type] is [CatalogType.Beans].
 */
@Serializable
internal data class CatalogSelection(
    val query: String = "",
    val type: CatalogType = CatalogType.All,
    val roast: RoastGroup? = null,
    val origin: BeanOrigin? = null,
    val process: String? = null,
    @Serializable(with = PersistentSetSerializer::class)
    val flavorTags: PersistentSet<FlavorTagId> = persistentSetOf(),
    val isInBags: Boolean = false,
) {
    fun withoutBeanFilters() = CatalogSelection(query, type)
}

/** A bean of the catalog. [isInBags] is true when the user has an open bag of it. */
internal data class CatalogBean(val item: BeanWithRoaster, val isInBags: Boolean = false)

/** The part of the catalog to show. */
internal data class CatalogMatches(
    val beans: ImmutableList<CatalogBean> = persistentListOf(),
    val roasters: ImmutableList<Roaster> = persistentListOf(),
    val grinders: ImmutableList<GrinderModel> = persistentListOf(),
    val brewers: ImmutableList<BrewerModel> = persistentListOf(),
    val isEmpty: Boolean = false,
)

/** The values of the beans in the catalog to filter on. */
internal data class BeanFilterOptions(
    val origins: ImmutableList<BeanOrigin> = persistentListOf(),
    val processes: ImmutableList<String> = persistentListOf(),
    val flavorTags: ImmutableList<FlavorTag> = persistentListOf(),
)

/**
 * The part of [catalog] that matches. [openBagBeans] are the beans the user has an open bag of, or
 * null when that is not known.
 */
internal fun CatalogSelection.applyTo(
    catalog: Catalog,
    openBagBeans: Set<BeanId>?,
): CatalogMatches {
    val words = query.split(' ').filter { it.isNotBlank() }
    fun <T> List<T>.matching(type: CatalogType, fields: (T) -> List<String?>): List<T> =
        if (this@applyTo.type != CatalogType.All && this@applyTo.type != type) emptyList()
        else
            filter { row ->
                val texts = fields(row).filterNotNull()
                words.all { word -> texts.any { it.contains(word, ignoreCase = true) } }
            }
    val matches =
        CatalogMatches(
            beans =
                catalog.beans
                    .matching(CatalogType.Beans) { it.searchedFields() }
                    .map { CatalogBean(it, openBagBeans.orEmpty().contains(it.bean.id)) }
                    .filter {
                        type != CatalogType.Beans ||
                            accepts(it.item.bean) &&
                                (!isInBags || openBagBeans == null || it.isInBags)
                    }
                    .toImmutableList(),
            roasters =
                catalog.roasters
                    .matching(CatalogType.Roasters) { listOf(it.name, it.country) }
                    .toImmutableList(),
            grinders =
                catalog.grinders
                    .matching(CatalogType.Grinders) { it.aliases + it.fullName }
                    .toImmutableList(),
            brewers =
                catalog.brewers
                    .matching(CatalogType.Brewers) { it.aliases + it.fullName }
                    .toImmutableList(),
        )
    // Without a match there is nothing in it but the defaults.
    return matches.copy(isEmpty = matches == CatalogMatches())
}

/** What the beans in this catalog can be filtered on. Values that differ in case are the same. */
internal fun Catalog.beanFilterOptions(): BeanFilterOptions {
    val all = beans.map { it.bean }
    val countries = all.filter { !it.isBlend }.map { it.originCountry }.distinctTexts()
    val blend = if (all.any { it.isBlend }) listOf(BeanOrigin(null)) else emptyList()
    val used = all.flatMap { it.flavorTags }.toSet()
    return BeanFilterOptions(
        origins = (countries.map(::BeanOrigin) + blend).toImmutableList(),
        processes = all.map { it.process }.distinctTexts().toImmutableList(),
        flavorTags = flavorTags.filter { it.id in used }.toImmutableList(),
    )
}

private fun List<String?>.distinctTexts(): List<String> =
    filterNotNull().distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

private fun BeanWithRoaster.searchedFields(): List<String?> =
    bean.flavorNotes +
        listOf(
            bean.name,
            roasterName,
            bean.originCountry,
            bean.process,
            bean.variety,
            bean.barcode,
        )

private fun CatalogSelection.accepts(bean: Bean): Boolean =
    (roast == null || bean.roastLevel in roast.levels) &&
        (origin == null || origin.matches(bean)) &&
        (process == null || process.equals(bean.process, ignoreCase = true)) &&
        (flavorTags.isEmpty() || bean.flavorTags.any { it in flavorTags })

private fun BeanOrigin.matches(bean: Bean): Boolean =
    if (country == null) bean.isBlend
    else !bean.isBlend && country.equals(bean.originCountry, ignoreCase = true)

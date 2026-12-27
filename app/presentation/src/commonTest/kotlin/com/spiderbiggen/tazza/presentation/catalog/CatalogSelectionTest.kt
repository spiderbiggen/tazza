package com.spiderbiggen.tazza.presentation.catalog

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.bambinoPlus
import com.spiderbiggen.tazza.presentation.preview.blendBean
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.kiln
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleBeans
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList

class CatalogSelectionTest {
    private val fruity = FlavorTag(FlavorTagId("fruity"), "Fruity")
    private val floral = FlavorTag(FlavorTagId("floral"), "Floral")
    private val spicy = FlavorTag(FlavorTagId("spicy"), "Spicy")
    private val guji =
        completeBean.copy(
            id = BeanId("guji"),
            name = "Guji",
            originCountry = "ethiopia",
            process = "washed",
            roastLevel = RoastLevel.Light,
            flavorTags = listOf(floral.id),
        )
    private val sidamo =
        guji.copy(
            id = BeanId("sidamo"),
            name = "Sidamo",
            originCountry = "Ethiopia",
            process = "Natural",
            roastLevel = RoastLevel.Medium,
            flavorTags = listOf(fruity.id),
        )
    private val catalog =
        Catalog(
            beans = sampleBeans + BeanWithRoaster(guji, "Fornace") + BeanWithRoaster(sidamo, null),
            roasters = listOf(kiln),
            grinders = listOf(aliasedModel),
            brewers = listOf(bambinoPlus),
            flavorTags = listOf(fruity, floral, spicy),
        )

    private fun beans(selection: CatalogSelection, bags: Set<BeanId>? = null) =
        selection.applyTo(catalog, bags).beans.map { it.item.bean.name }

    private fun filtered(change: CatalogSelection.() -> CatalogSelection) =
        beans(CatalogSelection(type = CatalogType.Beans).change())

    @Test
    fun `given each type when applied then only that kind is left`() {
        val all = CatalogSelection().applyTo(catalog, null)
        assertEquals(listOf(5, 1, 1, 1), all.sizes())

        val expected =
            mapOf(
                CatalogType.Beans to listOf(5, 0, 0, 0),
                CatalogType.Roasters to listOf(0, 1, 0, 0),
                CatalogType.Grinders to listOf(0, 0, 1, 0),
                CatalogType.Brewers to listOf(0, 0, 0, 1),
            )
        expected.forEach { (type, sizes) ->
            assertEquals(sizes, CatalogSelection(type = type).applyTo(catalog, null).sizes())
        }
    }

    private fun CatalogMatches.sizes() =
        listOf(beans.size, roasters.size, grinders.size, brewers.size)

    @Test
    fun `given a search when applied then every field of a bean is searched`() {
        listOf("pink", "KILN", "colom", "washed bourbon", "caramel kiln", " apple  pink ").forEach {
            assertTrue(completeBean.name in beans(CatalogSelection(it)), it)
        }
        assertEquals(listOf("Pink Bourbon"), beans(CatalogSelection("kiln caramel")))
        assertEquals(emptyList(), beans(CatalogSelection("kiln mystery")))
    }

    @Test
    fun `given a search when applied then roasters and gear are searched too`() {
        assertEquals(listOf(kiln), CatalogSelection("nether kiln").applyTo(catalog, null).roasters)
        val breville = CatalogSelection("breville").applyTo(catalog, null)
        assertEquals(listOf(aliasedModel), breville.grinders)
        assertEquals(listOf(bambinoPlus), breville.brewers)
        assertTrue(CatalogSelection("tea").applyTo(catalog, null).isEmpty)
    }

    @Test
    fun `given each roast group when filtered then both of its levels match`() {
        assertEquals(listOf("Pink Bourbon", "Guji"), filtered { copy(roast = RoastGroup.Light) })
        assertEquals(listOf("Sidamo"), filtered { copy(roast = RoastGroup.Medium) })
        assertEquals(listOf("House Espresso"), filtered { copy(roast = RoastGroup.Dark) })
    }

    @Test
    fun `given an origin or process when filtered then case does not matter`() {
        assertEquals(
            listOf("Guji", "Sidamo"),
            filtered { copy(origin = BeanOrigin("Ethiopia")) },
        )
        assertEquals(listOf("Pink Bourbon", "Guji"), filtered { copy(process = "Washed") })
    }

    @Test
    fun `given a blend with a country when filtered then only blend finds it`() {
        assertEquals(listOf("House Espresso"), filtered { copy(origin = BeanOrigin(null)) })
        assertEquals(
            emptyList(),
            filtered { copy(origin = BeanOrigin(blendBean.originCountry)) },
        )
    }

    @Test
    fun `given flavours when filtered then any of them matches, next to every other filter`() {
        val both = persistentSetOf(fruity.id, floral.id)
        assertEquals(listOf("Guji", "Sidamo"), filtered { copy(flavorTags = both) })
        assertEquals(
            listOf("Guji"),
            filtered { copy(flavorTags = both, roast = RoastGroup.Light, query = "fornace") },
        )
    }

    @Test
    fun `given open bags when applied then their beans are marked and can be filtered`() {
        val bags = setOf(guji.id)
        val marked = CatalogSelection().applyTo(catalog, bags).beans.filter { it.isInBags }
        assertEquals(listOf("Guji"), marked.map { it.item.bean.name })

        val mine = CatalogSelection(type = CatalogType.Beans, isInBags = true)
        assertEquals(listOf("Guji"), beans(mine, bags))
        assertEquals(emptyList(), beans(mine, emptySet()))
        assertEquals(5, beans(mine, bags = null).size)
    }

    @Test
    fun `given bean filters when another type is chosen then they do not count`() {
        assertEquals(5, beans(CatalogSelection(roast = RoastGroup.Dark)).size)
    }

    @Test
    fun `given filters when cleared then the search and type are kept`() {
        val plain = CatalogSelection("guji", CatalogType.Beans)
        assertFalse(plain.hasBeanFilter)
        val filtered = plain.copy(process = "Washed", isInBags = true)
        assertTrue(filtered.hasBeanFilter)
        assertEquals(plain, filtered.withoutBeanFilters())
    }

    @Test
    fun `given a catalog when its options are read then each value is there once`() {
        val expected =
            BeanFilterOptions(
                origins = listOf("Colombia", "ethiopia", null).map(::BeanOrigin).toImmutableList(),
                processes = persistentListOf("Natural", "Washed"),
                flavorTags = persistentListOf(fruity, floral),
            )
        assertEquals(expected, catalog.beanFilterOptions())
        val empty = Catalog(listOf(BeanWithRoaster(nameOnlyBean, null)))
        assertEquals(BeanFilterOptions(), empty.beanFilterOptions())
    }
}

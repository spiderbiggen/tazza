package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.presentation.catalog.CatalogSelection
import com.spiderbiggen.tazza.presentation.preview.sampleBeanForm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.serialization.json.Json

class PersistentSetsTest {
    private val tags = persistentSetOf(FlavorTagId("fruity"), FlavorTagId("floral"))

    @Test
    fun `given an item when toggled then it is added or removed`() {
        assertEquals(setOf(1, 2), persistentSetOf(1).toggle(2))
        assertEquals(setOf(2), persistentSetOf(1, 2).toggle(1))
    }

    @Test
    fun `given flavour tags when kept as JSON then they are plain texts and come back`() {
        val selection = CatalogSelection(flavorTags = tags)
        val form = sampleBeanForm.copy(flavorTags = tags)

        val selectionJson = Json.encodeToString(selection)
        val formJson = Json.encodeToString(form)

        listOf(selectionJson, formJson).forEach {
            assertTrue(""""flavorTags":["fruity","floral"]""" in it, it)
        }
        assertEquals(selection, Json.decodeFromString<CatalogSelection>(selectionJson))
        assertEquals(form, Json.decodeFromString(formJson))
    }
}

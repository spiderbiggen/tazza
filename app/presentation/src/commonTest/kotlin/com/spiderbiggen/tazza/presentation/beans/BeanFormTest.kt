package com.spiderbiggen.tazza.presentation.beans

import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.presentation.preview.kilnRoaster
import com.spiderbiggen.tazza.presentation.preview.sampleBeanForm
import com.spiderbiggen.tazza.presentation.preview.sampleRoasters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BeanFormTest {
    private val ids = NewBeanIds(BeanId("bean"), RoasterId("roaster"))
    private val named = BeanForm(name = "Gesha")

    private fun typed(roaster: String) =
        named.copy(roaster = roaster).roasterSuggestions(sampleRoasters)

    @Test
    fun `given a name when checked then only a blank one cannot be saved`() {
        assertTrue(named.canSave)
        assertFalse(named.copy(name = "").canSave)
        assertFalse(named.copy(name = "  ").canSave)
    }

    @Test
    fun `given a full form when converted then every field is in the bean`() {
        val expected =
            Bean(
                id = BeanId("bean"),
                roasterId = kilnRoaster.id,
                name = "Pink Bourbon",
                originCountry = "Colombia",
                process = "Washed",
                variety = "Bourbon",
                roastLevel = RoastLevel.MediumLight,
                flavorNotes = listOf("Red apple", "Caramel"),
                flavorTags = listOf(FlavorTagId("fruity")),
                isBlend = true,
                barcode = null,
            )

        val form = sampleBeanForm.copy(isBlend = true)

        assertEquals(expected, form.toBean(ids))
        assertNull(form.toNewRoaster(ids))
    }

    @Test
    fun `given blank fields when converted then they are not set and the name is trimmed`() {
        val bean = BeanForm(name = " Gesha ", origin = " ", flavorNotes = " , plum ,").toBean(ids)

        assertEquals("Gesha", bean.name)
        assertNull(bean.originCountry)
        assertNull(bean.roasterId)
        assertEquals(listOf("plum"), bean.flavorNotes)
    }

    @Test
    fun `given part of a name in another case when typed then the roaster is suggested`() {
        assertEquals(RoasterSuggestions(listOf(kilnRoaster), canAdd = true), typed("kiln"))
    }

    @Test
    fun `given a whole name in another case when typed then adding it is not offered`() {
        assertEquals(RoasterSuggestions(listOf(kilnRoaster), canAdd = false), typed(" kiln & co "))
    }

    @Test
    fun `given no text when suggested then there is nothing to offer`() {
        assertEquals(RoasterSuggestions(emptyList(), canAdd = false), typed(" "))
    }

    @Test
    fun `given many matches when suggested then an equal name comes first`() {
        val many = List(9) { Roaster(RoasterId("$it"), "Roast $it", null, null) }
        val equal = Roaster(RoasterId("equal"), "Roast", null, null)

        val suggestions = named.copy(roaster = "roast").roasterSuggestions(many + equal)

        assertEquals(listOf(equal) + many.take(4), suggestions.existing)
    }

    @Test
    fun `given text without a choice when checked then it cannot be saved`() {
        val form = named.copy(roaster = "Kiln")

        assertTrue(form.needsRoasterChoice)
        assertFalse(form.canSave)
        assertTrue(form.copy(roaster = "").canSave)
    }

    @Test
    fun `given a chosen roaster when its text is changed then it is no longer chosen`() {
        val chosen = named.withRoaster(RoasterChoice(kilnRoaster.name, kilnRoaster.id))
        assertTrue(chosen.canSave)
        assertEquals(kilnRoaster.id, chosen.toBean(ids).roasterId)

        val changed = chosen.copy(roaster = "Kiln")

        assertFalse(changed.canSave)
        assertNull(changed.toBean(ids).roasterId)
    }

    @Test
    fun `given a new roaster when chosen then it is stored under its own id`() {
        val form = named.withRoaster(RoasterChoice("Nordlys", id = null))

        assertTrue(form.canSave)
        assertEquals(Roaster(RoasterId("roaster"), "Nordlys", null, null), form.toNewRoaster(ids))
    }

    @Test
    fun `given a flavour tag when toggled twice then it is gone again`() {
        val once = named.toggleTag(FlavorTagId("fruity"))

        assertEquals(setOf(FlavorTagId("fruity")), once.flavorTags)
        assertEquals(named, once.toggleTag(FlavorTagId("fruity")))
    }
}

package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodStart
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.espressoMethod
import com.spiderbiggen.tazza.presentation.preview.kettle
import com.spiderbiggen.tazza.presentation.preview.nudgedStart
import com.spiderbiggen.tazza.presentation.preview.oneDialGrinder
import com.spiderbiggen.tazza.presentation.preview.openBag
import com.spiderbiggen.tazza.presentation.preview.ownBambino
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleForm
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.preview.twoDialForm
import com.spiderbiggen.tazza.presentation.preview.twoDialGrinder
import com.spiderbiggen.tazza.presentation.preview.twoGrindersStart
import com.spiderbiggen.tazza.presentation.preview.with
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class LogBrewFormTest {
    private val attempt = SaveAttempt(BrewId("id"), Instant.parse("2026-12-22T08:00:00Z"))
    private val required = LogBrewForm(grinderId = oneDialGrinder.id, main = "14", dose = "18")

    @Test
    fun `given only the required fields when checked then the form can be saved`() {
        val expected =
            Brew(
                id = BrewId("id"),
                brewedAt = attempt.brewedAt,
                beanId = completeBean.id,
                grinderId = oneDialGrinder.id,
                methodId = espressoMethod.id,
                grind = GrindSetting(14.0),
                doseG = 18.0,
            )

        assertTrue(required.canSave(sampleStart))
        assertEquals(expected, required.toBrew(completeBean.id, sampleStart, attempt))
    }

    @Test
    fun `given every field when turned into a brew then each is there`() {
        val form = sampleForm.copy(tasteTags = " lemon, ,plum ", notes = " Fast\n", yield = "36,5")

        val brew = form.toBrew(completeBean.id, sampleStart, attempt)

        assertEquals(36.5, brew?.yieldG)
        assertEquals(28.0, brew?.timeS)
        assertEquals(BrewRating.Balanced, brew?.rating)
        assertEquals(4, brew?.score)
        assertEquals(listOf("lemon", "plum"), brew?.tasteTags)
        assertEquals("Fast", brew?.notes)
    }

    @Test
    fun `given a bag that is not offered when turned into a brew then it is left out`() {
        val start = sampleStart.copy(bags = listOf(openBag))
        fun bagOf(id: BagId?) =
            required.copy(bagId = id).toBrew(completeBean.id, start, attempt)?.bagId

        assertEquals(openBag.id, bagOf(openBag.id))
        assertNull(bagOf(BagId("gone")))
        assertNull(bagOf(null))
    }

    @Test
    fun `given an invalid field when checked then the form cannot be saved`() {
        val invalid =
            listOf(
                required.copy(grinderId = null),
                required.copy(grinderId = UserGrinderId("gone")),
                required.copy(main = ""),
                required.copy(main = "0"),
                required.copy(main = "61"),
                required.copy(dose = ""),
                required.copy(dose = "0"),
                required.copy(yield = "x"),
                required.copy(yield = "0"),
                required.copy(time = "0"),
            )
        invalid.forEach {
            assertFalse(it.canSave(sampleStart), "$it")
            assertNull(it.toBrew(completeBean.id, sampleStart, attempt), "$it")
        }
    }

    @Test
    fun `given two dials when checked then both need a value inside their range`() {
        assertTrue(twoDialForm.canSave(twoGrindersStart))
        listOf("", "9.5").forEach {
            assertFalse(twoDialForm.copy(fine = it).canSave(twoGrindersStart), it)
        }
        val brew = twoDialForm.toBrew(completeBean.id, twoGrindersStart, attempt)
        assertEquals(GrindSetting(4.0, 7.0), brew?.grind)
    }

    @Test
    fun `given a selected grinder when started then its grind and dose are filled in`() {
        val form = LogBrewForm().startedFrom(sampleStart)

        assertEquals(required.copy(isStarted = true, methodId = espressoMethod.id), form)
        assertEquals(form.copy(dose = "17"), form.copy(dose = "17").startedFrom(sampleStart))
    }

    @Test
    fun `given no selected grinder when started then every value is empty`() {
        val start = twoGrindersStart.with(selectedGrinder = null)

        assertEquals(
            LogBrewForm(isStarted = true, methodId = espressoMethod.id),
            LogBrewForm().startedFrom(start),
        )
    }

    @Test
    fun `given another grinder when chosen then its grind replaces the old one`() {
        val form = required.withGrinder(twoDialGrinder, previous = oneDialGrinder)

        assertEquals(twoDialGrinder.id, form.grinderId)
        assertEquals(listOf("4", "7", "16"), listOf(form.main, form.fine, form.dose))
    }

    @Test
    fun `given a typed dose when another grinder is chosen then the dose is kept`() {
        val form = required.copy(dose = "19").withGrinder(twoDialGrinder, oneDialGrinder)

        assertEquals("19", form.dose)
    }

    @Test
    fun `given the chosen grinder when chosen again then typed values are kept`() {
        val form = required.copy(main = "20")

        assertEquals(form, form.withGrinder(oneDialGrinder, oneDialGrinder))
    }

    @Test
    fun `given a nudge when started then the last setting is filled in and the nudge offered`() {
        val grinder = nudgedStart.methods.first().grinders.first()
        val form = LogBrewForm().startedFrom(nudgedStart)

        assertEquals("14", form.main)
        assertEquals(GrindSetting(13.0), form.suggestedGrind(grinder))
    }

    @Test
    fun `given a suggestion when taken then only the grind changes and the offer is gone`() {
        val (oneDial, twoDials) = nudgedStart.methods.first().grinders
        val single = sampleForm.withGrind(oneDial.nudge?.suggested)
        val double = twoDialForm.withGrind(twoDials.nudge?.suggested)

        assertEquals(sampleForm.copy(main = "13"), single)
        assertEquals(twoDialForm.copy(fine = "7.5"), double)
        assertNull(single.suggestedGrind(oneDial))
        assertNull(double.suggestedGrind(twoDials))
        assertNull(twoDialForm.copy(fine = "7,50").suggestedGrind(twoDials))
    }

    @Test
    fun `given another grinder when chosen then its own suggestion is offered`() {
        val (oneDial, twoDials) = nudgedStart.methods.first().grinders
        val form = sampleForm.withGrinder(twoDials, previous = oneDial)

        assertEquals("4" to "7", form.main to form.fine)
        assertEquals(GrindSetting(4.0, 7.5), form.suggestedGrind(twoDials))
        assertNull(form.suggestedGrind(twoDialGrinder))
    }

    @Test
    fun `given a nudge that changes nothing when started then nothing is offered`() {
        val last = GrindSetting(14.0)
        listOf(BrewRating.Balanced, BrewRating.Sour).forEach {
            val grinder = oneDialGrinder.copy(nudge = GrindNudge(last, it, suggested = last))
            assertNull(sampleForm.suggestedGrind(grinder))
            assertNull(sampleForm.copy(main = "20").suggestedGrind(grinder))
        }
    }

    private val brewed =
        sampleStart.copy(
            methods =
                listOf(
                    sampleStart.methods.first().copy(brewers = listOf(ownBambino)),
                    MethodStart(
                        pourOverMethod,
                        listOf(oneDialGrinder.copy(grind = GrindSetting(40.0), doseG = 15.0)),
                        oneDialGrinder.id,
                        listOf(kettle),
                        kettle.brewer.id,
                    ),
                )
        )

    @Test
    fun `given another method when chosen then it brings its own values`() {
        val pourOver = brewed.methods.last()
        val started = LogBrewForm().startedFrom(brewed).copy(yield = "36", recipeId = RecipeId("r"))

        val form = started.withMethod(pourOver, brewed)

        assertEquals(listOf("40", "15"), listOf(form.main, form.dose))
        assertEquals(kettle.brewer.id to null, form.brewerId to form.recipeId)
        assertEquals("19", started.copy(dose = "19").withMethod(pourOver, brewed).dose)
        assertEquals(form, form.withMethod(pourOver, brewed))
        assertNull(form.toBrew(completeBean.id, brewed, attempt)?.yieldG)
    }

    @Test
    fun `given a pour-over when turned into a brew then water and temperature are there`() {
        val form =
            LogBrewForm()
                .startedFrom(brewed)
                .withMethod(brewed.methods.last(), brewed)
                .copy(water = "250", temperature = "94")

        val brew = form.toBrew(completeBean.id, brewed, attempt)

        assertEquals(pourOverMethod.id, brew?.methodId)
        assertEquals(250.0 to 94.0, brew?.waterG to brew?.waterTempC)
        assertEquals(kettle.brewer.id, brew?.brewerId)
        listOf(form.copy(water = "x"), form.copy(temperature = "101")).forEach {
            assertFalse(it.canSave(brewed), "$it")
        }
    }

    @Test
    fun `given a brewer without a temperature when turned into a brew then it is left out`() {
        val form = required.copy(brewerId = ownBambino.brewer.id, temperature = "bad")

        assertTrue(form.canSave(brewed))
        assertNull(form.toBrew(completeBean.id, brewed, attempt)?.waterTempC)
    }

    private val plan =
        BrewPlan(
            pourOverMethod.id,
            recipeId = RecipeId("everyday"),
            recipeName = "Everyday pour-over",
            grinderId = oneDialGrinder.id,
            main = 42.0,
            doseG = 15.5,
            targetG = 250.0,
            waterTempC = 94.0,
            timeS = 170.0,
        )

    @Test
    fun `given a plan when started then its values are filled in and its recipe is stored`() {
        val form = LogBrewForm().startedFrom(brewed, plan)

        assertEquals(
            listOf("42", "15.5", "250", "94", "170"),
            form.run { listOf(main, dose, water, temperature, time) },
        )
        val brew = form.toBrew(completeBean.id, brewed, attempt)
        assertEquals("everyday", brew?.recipeId?.value)
    }

    @Test
    fun `given a plan with a brewer when started then that one is chosen instead of the last`() {
        val other = ownBambino.copy(brewer = ownBambino.brewer.copy(id = UserBrewerId("other")))
        val start =
            brewed.copy(
                methods =
                    brewed.methods.map {
                        it.copy(
                            brewers = listOf(ownBambino, other),
                            selectedBrewer = ownBambino.brewer.id,
                        )
                    }
            )

        assertEquals(
            listOf(other.brewer.id, ownBambino.brewer.id),
            listOf("other", "gone").map {
                LogBrewForm().startedFrom(start, plan.copy(brewerId = UserBrewerId(it))).brewerId
            },
        )
    }

    @Test
    fun `given a plan for espresso when started then its target is not taken as the yield`() {
        val espresso = plan.copy(methodId = espressoMethod.id, grinderId = null, main = 14.0)

        val form = LogBrewForm().startedFrom(brewed, espresso)

        assertEquals(listOf("", "", "", null), form.run { listOf(yield, water, main, grinderId) })
    }
}

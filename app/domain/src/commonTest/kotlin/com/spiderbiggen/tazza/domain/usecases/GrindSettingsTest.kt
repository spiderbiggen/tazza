package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodGrind
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.models.UsualGrind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class GrindSettingsTest {
    private val start = Instant.parse("2026-12-01T08:00:00Z")
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val pour = Method(MethodId("pour"), "Pour-over", MethodCategory.Filter)
    private val model =
        GrinderModel(
            GrinderModelId("model"),
            "Brand",
            "Name",
            FinerIs.Lower,
            DialRange(0.0, 60.0, 1.0),
            fine = DialRange(0.0, 9.0, 0.5),
        )
    private val grinder = UserGrinder(UserGrinderId("own"), model.id, null, null)
    private val usual =
        GrindReference(espresso.id, GrindSetting(12.0, 3.0), start, mapOf(BeanId("bean") to -1.0))
    private val usualPour = GrindReference(pour.id, GrindSetting(25.0, 0.0), start)

    private fun recipe(vararg ranges: GrindRange) =
        Recipe(RecipeId("r"), "Recipe", pour.id, 15.0, 250.0, start, grindRanges = ranges.toList())

    private fun home(grinder: UserGrinder = this.grinder) =
        Home(
            bags = emptyList(),
            methods = listOf(espresso, pour),
            gear = Gear(listOf(OwnGrinder(grinder, model)), emptyList()),
            recipes =
                listOf(
                    recipe(GrindRange(model.id, 24.0, 28.0)),
                    recipe(
                        GrindRange(model.id, 22.0, 26.0),
                        GrindRange(GrinderModelId("other"), 1.0, 99.0),
                    ),
                ),
            references = mapOf(grinder.id to listOf(usual, usualPour)),
        )

    @Test
    fun `given recipes and references when asked for a grinder then each method has its own`() {
        assertEquals(
            listOf(
                MethodGrind(espresso, null, usual),
                MethodGrind(pour, 22.0..28.0, usualPour),
            ),
            home().grindSettings(grinder.id)?.methods,
        )
        assertNull(home().grindSettings(UserGrinderId("other")))
    }

    @Test
    fun `given moved burrs when asked for a grinder then older settings are gone`() {
        val moved = home(grinder.copy(calibratedAt = start + 1.days))

        val settings = assertNotNull(moved.grindSettings(grinder.id))

        assertEquals(listOf(null, null), settings.methods.map { it.usual })
        assertEquals(
            listOf(GrindSetting(30.0, 4.5), GrindSetting(25.0, 4.5)),
            settings.methods.map(settings::startFor),
        )
    }

    @Test
    fun `given usual settings when changed then the rest of the references stays`() {
        val settings = assertNotNull(home().grindSettings(grinder.id))
        val now = start + 2.days
        val other = GrindSetting(11.0, 3.0)

        assertEquals(
            listOf(usual.copy(grind = other, setAt = now), usualPour),
            settings.referencesFor(
                mapOf(
                    espresso.id to UsualGrind(other, usual.beanOffsets),
                    pour.id to UsualGrind(usualPour.grind),
                ),
                now,
            ),
        )
        assertEquals(emptyList(), settings.referencesFor(emptyMap(), now))
        val offsets = mapOf(BeanId("other") to 2.0)
        assertEquals(
            listOf(usual.copy(beanOffsets = offsets)),
            settings.referencesFor(mapOf(espresso.id to UsualGrind(usual.grind, offsets)), now),
        )
        val unset = settings.copy(methods = listOf(MethodGrind(espresso, null, null)))
        assertEquals(
            listOf(GrindReference(espresso.id, other, now)),
            unset.referencesFor(mapOf(espresso.id to UsualGrind(other)), now),
        )
    }
}

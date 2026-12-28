package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ObserveBeanBrewsTest {
    private val beanId = BeanId("bean")
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val pourOver = Method(MethodId("pour-over"), "Pour-over", MethodCategory.Filter)
    private val model =
        GrinderModel(
            GrinderModelId("model"),
            "Sage",
            "Pro",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val kitchen = UserGrinder(UserGrinderId("kitchen"), model.id, "Kitchen", null)
    private val office = UserGrinder(UserGrinderId("office"), model.id, "Office", null)

    private val sour = brew(at = 1, kitchen, espresso, setting = 14.0, BrewRating.Sour)
    private val nudge =
        GrindNudge(GrindSetting(14.0), BrewRating.Sour, suggested = GrindSetting(13.0))

    private val data = FakeData()
    private var brews by data.brews.rows
    private var methods by data.methods.builtIn
    private var models by data.grinders.models
    private var grinders by data.grinders.own

    init {
        brews = listOf(sour)
        methods = listOf(pourOver, espresso)
        models = listOf(model)
        grinders = listOf(kitchen, office)
    }

    private fun brew(
        at: Long,
        grinder: UserGrinder,
        method: Method,
        setting: Double,
        rating: BrewRating,
    ) =
        Brew(
            id = BrewId("$at"),
            brewedAt = Instant.fromEpochSeconds(at),
            beanId = beanId,
            grinderId = grinder.id,
            methodId = method.id,
            grind = GrindSetting(setting),
            doseG = 18.0,
            rating = rating,
        )

    private suspend fun observed() = data.observeBeanBrews(beanId).first()

    /** What is observed without the names of the methods, which most tests are not about. */
    private suspend fun withoutNames() = observed().value.copy(methodNames = emptyMap())

    @Test
    fun `given methods when observed then their names come with the brews`() = runTest {
        val names = mapOf(pourOver.id to "Pour-over", espresso.id to "Espresso")
        assertEquals(names, observed().value.methodNames)

        methods = emptyList()
        assertEquals(emptyMap(), observed().value.methodNames)
    }

    @Test
    fun `given a rated espresso when observed then its nudge comes with the brews`() = runTest {
        brews = listOf(sour, sour.copy(id = BrewId("other"), beanId = BeanId("other")))

        assertEquals(BeanBrews(listOf(sour), nudge), withoutNames())
    }

    @Test
    fun `given several grinders when observed then the nudge is for the latest used one`() =
        runTest {
            val latest = brew(at = 2, office, espresso, setting = 9.0, BrewRating.Bitter)
            brews = listOf(latest, sour)

            val expected = GrindNudge(GrindSetting(9.0), BrewRating.Bitter, GrindSetting(10.0))
            assertEquals(expected, observed().value.nudge)
        }

    @Test
    fun `given a newer brew with another method when observed then the espresso counts`() =
        runTest {
            val filter = brew(at = 2, office, pourOver, setting = 40.0, BrewRating.Bitter)
            brews = listOf(filter, sour)

            assertEquals(BeanBrews(listOf(filter, sour), nudge), withoutNames())
        }

    @Test
    fun `given the latest grinder is no longer listed when observed then there is no nudge`() =
        runTest {
            val gone = brew(at = 2, office, espresso, setting = 9.0, BrewRating.Sour)
            brews = listOf(gone, sour)
            grinders = listOf(kitchen)

            assertEquals(BeanBrews(listOf(gone, sour), nudge = null), withoutNames())
        }

    @Test
    fun `given no brews when observed then there is no nudge`() = runTest {
        brews = emptyList()

        assertEquals(BeanBrews(emptyList(), nudge = null), withoutNames())
    }

    @Test
    fun `given anything but the brews is missing when observed then only the nudge is`() = runTest {
        val expected = BeanBrews(listOf(sour), nudge = null)

        methods = emptyList()
        data.methods.builtIn.forget()
        assertEquals(expected, withoutNames())
        assertEquals(true, observed().isComplete)
        methods = listOf(espresso)
        models = emptyList()
        assertEquals(expected, withoutNames())
        models = listOf(model)
        grinders = emptyList()
        assertEquals(expected, withoutNames())
    }

    @Test
    fun `given brews that were not loaded when observed then it is not complete`() = runTest {
        data.brews.rows.forget()

        assertEquals(false, observed().isComplete)
    }
}

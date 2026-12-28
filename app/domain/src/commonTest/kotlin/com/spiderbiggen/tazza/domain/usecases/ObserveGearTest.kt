package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ObserveGearTest {
    private val grinderModel =
        GrinderModel(
            GrinderModelId("smart"),
            "Sage",
            "Smart",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val brewerModel =
        BrewerModel(
            BrewerModelId("v60"),
            "Hario",
            "V60",
            MethodCategory.Filter,
            TempControl.Adjustable,
        )
    private val grinder = UserGrinder(UserGrinderId("g"), grinderModel.id, "Kitchen", null)
    private val brewer = UserBrewer(UserBrewerId("b"), brewerModel.id)
    private val data = FakeData()

    init {
        data.grinders.models.value = Stored(listOf(grinderModel), isComplete = false)
        data.grinders.own.value = Stored(listOf(grinder), isComplete = true)
        data.brewers.models.value = Stored(listOf(brewerModel), isComplete = false)
        data.brewers.own.value = Stored(listOf(brewer), isComplete = true)
    }

    @Test
    fun `given own gear when observed then each has its model and a name`() = runTest {
        val gear = data.observeGear().first()

        val expected =
            Gear(
                listOf(OwnGrinder(grinder, grinderModel)),
                listOf(OwnBrewer(brewer, brewerModel)),
            )
        assertEquals(Stored(expected, isComplete = true), gear)
        assertEquals("Kitchen", gear.value.grinders.single().name)
        assertEquals("Hario V60", gear.value.brewers.single().name)
    }

    @Test
    fun `given a model that is not there when observed then its gear is left out`() = runTest {
        data.grinders.models.value = Stored(emptyList(), isComplete = false)

        assertEquals(emptyList(), data.observeGear().first().value.grinders)
    }

    @Test
    fun `given own gear that was not loaded when observed then it is not complete`() = runTest {
        data.brewers.own.forget()

        assertEquals(false, data.observeGear().first().isComplete)
    }
}

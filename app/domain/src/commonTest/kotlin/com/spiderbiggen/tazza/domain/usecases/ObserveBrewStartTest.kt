package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DeletedReferences
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.GrinderStart
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.MethodStart
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class ObserveBrewStartTest {
    private val bean = bean("bean")
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val pourOver = Method(MethodId("pour-over"), "Pour-over", MethodCategory.Filter)
    private val model =
        GrinderModel(
            GrinderModelId("m1"),
            "Sage",
            "Pro",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val kitchen = UserGrinder(UserGrinderId("kitchen"), model.id, "Kitchen", null)
    private val office = UserGrinder(UserGrinderId("office"), model.id, null, null)

    private val data = FakeData()
    private var methods by data.methods.builtIn
    private var grinders by data.grinders.own
    private var brews by data.brews.rows
    private var bags by data.bags.rows

    init {
        data.beans.rows.value = Stored(listOf(bean), isComplete = true)
        data.grinders.models.value = Stored(listOf(model), isComplete = true)
        methods = listOf(pourOver, espresso)
        grinders = listOf(kitchen)
    }

    private fun brew(
        hour: Int,
        grinder: UserGrinder = kitchen,
        method: Method = espresso,
        setting: Double = 14.0,
        beanId: BeanId = bean.id,
        doseG: Double = 18.0,
        rating: BrewRating? = null,
    ) =
        Brew(
            id = BrewId("$hour"),
            brewedAt = at(hour),
            beanId = beanId,
            grinderId = grinder.id,
            methodId = method.id,
            grind = GrindSetting(setting),
            doseG = doseG,
            yieldG = 36.0,
            rating = rating,
        )

    private fun at(hour: Int) = Instant.fromEpochSeconds(hour * SECONDS_PER_HOUR)

    private val firstBag = Bag(BagId("first"), bean.id)
    private val secondBag = Bag(BagId("second"), bean.id)

    private var brewers = emptyList<OwnBrewer>()
        set(value) {
            field = value
            data.brewers.models.value = Stored(value.map { it.model }, isComplete = true)
            data.brewers.own.value = Stored(value.map { it.brewer }, isComplete = true)
        }

    private fun brewer(id: String, category: MethodCategory) =
        OwnBrewer(
            UserBrewer(UserBrewerId(id), BrewerModelId(id)),
            BrewerModel(BrewerModelId(id), "Brand", id, category, TempControl.Adjustable),
        )

    /** The part for espresso, which most tests are about. */
    private val BrewStart.espresso
        get() = methods.single { it.method.id == this@ObserveBrewStartTest.espresso.id }

    private suspend fun observed(id: BeanId = bean.id, bagId: BagId? = null) =
        data.observeBrewStart(id, bagId).first()

    private suspend fun loadedStart(bagId: BagId? = null) =
        assertNotNull(observed(bagId = bagId).value)

    @Test
    fun `given an earlier espresso when started then its grind and dose are used`() = runTest {
        brews = listOf(brew(hour = 2, setting = 13.0), brew(hour = 1, setting = 20.0))

        val expected =
            GrinderStart(
                id = kitchen.id,
                name = "Kitchen",
                main = model.main,
                fine = null,
                grind = GrindSetting(13.0),
                doseG = 18.0,
            )
        assertEquals(
            BrewStart(
                "Bean bean",
                listOf(
                    MethodStart(
                        pourOver,
                        listOf(expected.copy(grind = null, doseG = null)),
                        kitchen.id,
                    ),
                    MethodStart(espresso, listOf(expected), kitchen.id),
                ),
                espresso.id,
                brews = listOf(brew(hour = 2, setting = 13.0), brew(hour = 1, setting = 20.0)),
            ),
            loadedStart(),
        )
    }

    @Test
    fun `given a calibration after the last brew when started then only the dose is used`() =
        runTest {
            grinders = listOf(kitchen.copy(calibratedAt = at(2)))
            brews = listOf(brew(hour = 1))

            val grinder = loadedStart().espresso.grinders.single()

            assertNull(grinder.grind)
            assertEquals(18.0, grinder.doseG)
        }

    @Test
    fun `given a calibration before the last brew when started then its grind is used`() = runTest {
        grinders = listOf(kitchen.copy(calibratedAt = at(2)))
        brews = listOf(brew(hour = 2))

        assertEquals(GrindSetting(14.0), loadedStart().espresso.grinders.single().grind)
    }

    @Test
    fun `given no espresso yet when started then grind and dose are empty`() = runTest {
        brews = listOf(brew(hour = 1, method = pourOver))

        val start = loadedStart().espresso

        assertEquals(kitchen.id, start.selectedGrinder)
        assertNull(start.grinders.single().grind)
        assertNull(start.grinders.single().doseG)
    }

    @Test
    fun `given only espressos with other beans when started then the latest one is used`() =
        runTest {
            val other = BeanId("other")
            brews =
                listOf(
                    brew(hour = 3, method = pourOver, setting = 40.0, beanId = other),
                    brew(hour = 2, setting = 12.0, beanId = other, doseG = 17.0),
                    brew(hour = 1, setting = 20.0, beanId = other),
                )

            val grinder = loadedStart().espresso.grinders.single()

            assertEquals(GrindSetting(12.0) to 17.0, grinder.grind to grinder.doseG)
        }

    @Test
    fun `given a newer espresso with another bean when started then that of the bean is used`() =
        runTest {
            brews =
                listOf(
                    brew(hour = 2, setting = 12.0, beanId = BeanId("other"), doseG = 17.0),
                    brew(hour = 1, setting = 20.0),
                )

            val grinder = loadedStart().espresso.grinders.single()

            assertEquals(GrindSetting(20.0) to 18.0, grinder.grind to grinder.doseG)
        }

    @Test
    fun `given only another bean was brewed since the calibration when started then its grind is used`() =
        runTest {
            grinders = listOf(kitchen.copy(calibratedAt = at(2)))
            brews =
                listOf(
                    brew(hour = 3, setting = 9.0, beanId = BeanId("other"), doseG = 17.0),
                    brew(hour = 1),
                )

            val grinder = loadedStart().espresso.grinders.single()

            assertEquals(GrindSetting(9.0) to 18.0, grinder.grind to grinder.doseG)
        }

    @Test
    fun `given several grinders when only another bean was brewed then none is selected`() =
        runTest {
            grinders = listOf(kitchen, office)
            brews = listOf(brew(hour = 1, beanId = BeanId("other")))

            assertNull(loadedStart().espresso.selectedGrinder)
        }

    @Test
    fun `given no grinder when started then none is selected`() = runTest {
        grinders = emptyList()

        val start = loadedStart().espresso

        assertEquals(emptyList(), start.grinders)
        assertNull(start.selectedGrinder)
    }

    @Test
    fun `given several grinders when started then the latest used one is selected`() = runTest {
        grinders = listOf(kitchen, office)
        brews = listOf(brew(2, office, setting = 9.0), brew(1, kitchen))

        val start = loadedStart().espresso

        assertEquals(office.id, start.selectedGrinder)
        assertEquals(listOf("Kitchen", "Sage Pro"), start.grinders.map { it.name })
        assertEquals(listOf(14.0, 9.0), start.grinders.map { it.grind?.main })
    }

    @Test
    fun `given rated espressos on several grinders when started then each has its own nudge`() =
        runTest {
            grinders = listOf(kitchen, office)
            brews =
                listOf(
                    brew(3, office, setting = 9.0, rating = BrewRating.Bitter),
                    brew(
                        2,
                        office,
                        method = pourOver,
                        setting = 40.0,
                        rating = BrewRating.Sour,
                    ),
                    brew(1, kitchen, rating = BrewRating.Sour),
                )

            val (first, second) = loadedStart().espresso.grinders

            val finer = GrindNudge(GrindSetting(14.0), BrewRating.Sour, GrindSetting(13.0))
            assertEquals(finer, first.nudge)
            assertEquals(GrindSetting(14.0) to 18.0, first.grind to first.doseG)
            val coarser = GrindNudge(GrindSetting(9.0), BrewRating.Bitter, GrindSetting(10.0))
            assertEquals(coarser, second.nudge)
            assertEquals(GrindSetting(9.0), second.grind)
        }

    @Test
    fun `given a sour espresso with another bean when started then its grind has no nudge`() =
        runTest {
            val other = BeanId("other")
            brews = listOf(brew(hour = 1, beanId = other, rating = BrewRating.Sour))

            val grinder = loadedStart().espresso.grinders.single()

            assertEquals(GrindSetting(14.0), grinder.grind)
            assertNull(grinder.nudge)
        }

    @Test
    fun `given several unused grinders when started then none is selected`() = runTest {
        grinders = listOf(kitchen, office)

        assertNull(loadedStart().espresso.selectedGrinder)
    }

    @Test
    fun `given no bean or no method when started then there is nothing to start from`() = runTest {
        assertEquals(Stored(null, isComplete = true), observed(BeanId("gone")))

        methods = emptyList()
        assertNull(observed().value)
    }

    @Test
    fun `given only the user's own rows when started then it is complete`() = runTest {
        data.beans.rows.forget()
        data.grinders.models.forget()
        assertEquals(true, observed().isComplete)

        data.grinders.own.forget()
        assertEquals(false, observed().isComplete)
        grinders = listOf(kitchen)
        data.bags.rows.forget()
        assertEquals(false, observed().isComplete)
    }

    @Test
    fun `given one open bag when started then it is selected and finished ones are left out`() =
        runTest {
            bags =
                listOf(
                    firstBag.copy(finishedOn = LocalDate(2026, 12, 1)),
                    secondBag,
                    Bag(BagId("other"), BeanId("other")),
                )

            val start = loadedStart()

            assertEquals(listOf(secondBag) to secondBag.id, start.bags to start.selectedBag)
        }

    @Test
    fun `given two open bags when started then the last used one is selected`() = runTest {
        bags = listOf(firstBag, secondBag)
        assertNull(loadedStart().selectedBag)

        brews = listOf(brew(hour = 1).copy(bagId = secondBag.id))
        assertEquals(secondBag.id, loadedStart().selectedBag)
    }

    @Test
    fun `given a chosen bag when started then it goes before the last used one`() = runTest {
        bags = listOf(firstBag, secondBag)
        brews = listOf(brew(hour = 1).copy(bagId = secondBag.id))

        assertEquals(firstBag.id, loadedStart(firstBag.id).selectedBag)
    }

    @Test
    fun `given a brewer or a brew when started then they decide the method`() = runTest {
        assertEquals(pourOver.id, loadedStart().selectedMethod)

        brewers = listOf(brewer("gaggia", MethodCategory.Espresso))
        assertEquals(espresso.id, loadedStart().selectedMethod)

        brews = listOf(brew(2, beanId = BeanId("other")), brew(1, method = pourOver))
        assertEquals(pourOver.id, loadedStart().selectedMethod)
    }

    @Test
    fun `given brewers when started then each method has its own and the last used one`() =
        runTest {
            val (v60, kalita) =
                listOf(
                    brewer("v60", MethodCategory.Filter),
                    brewer("kalita", MethodCategory.Filter),
                )
            val gaggia = brewer("gaggia", MethodCategory.Espresso)
            brewers = listOf(v60, gaggia, kalita)

            val (pour, shot) = loadedStart().methods
            assertEquals(listOf(v60, kalita) to null, pour.brewers to pour.selectedBrewer)
            assertEquals(listOf(gaggia) to gaggia.brewer.id, shot.brewers to shot.selectedBrewer)

            brews = listOf(brew(1, method = pourOver).copy(brewerId = kalita.brewer.id))
            assertEquals(kalita.brewer.id, loadedStart().methods.first().selectedBrewer)
        }

    private companion object {
        const val SECONDS_PER_HOUR = 3600L
    }

    @Test
    fun `given a brew from a finished bag when corrected then that bag is there and no nudge`() =
        runTest {
            val finished = secondBag.copy(finishedOn = LocalDate(2026, 12, 1))
            bags = listOf(firstBag, finished, finished.copy(id = BagId("third")))
            val sour = brew(hour = 2, rating = BrewRating.Sour).copy(bagId = finished.id)
            brews = listOf(sour, brew(hour = 1, beanId = BeanId("other")))
            val start = loadedStart()
            assertEquals(listOf(sour), start.brews)
            assertEquals(listOf(firstBag), start.bags)
            assertNotNull(start.espresso.grinders.single().nudge)

            val correction = start.toCorrect(sour)

            assertEquals(listOf(firstBag, finished), correction.bags)
            assertNull(correction.espresso.grinders.single().nudge)
        }

    @Test
    fun `given a brew whose gear was deleted when corrected then it can keep all of it`() =
        runTest {
            val made =
                brew(
                        hour = 1,
                        grinder = office,
                        method = Method(MethodId("moka"), "", MethodCategory.Other),
                    )
                    .copy(
                        grind = GrindSetting(4.0, 7.5),
                        bagId = BagId("gone"),
                        brewerId = UserBrewerId("sold"),
                        yieldG = null,
                        waterG = 90.0,
                        waterTempC = 94.0,
                    )
            brews = listOf(made)

            val correction = loadedStart().toCorrect(made)

            assertEquals(
                DeletedReferences(made.grinderId, made.bagId, made.brewerId, made.methodId),
                correction.deleted,
            )
            assertEquals(made.bagId, correction.bags.single().id)
            val method = correction.methods.last()
            assertEquals(
                made.methodId to MethodCategory.Filter,
                method.method.id to method.method.category,
            )
            assertEquals(listOf(kitchen.id, office.id), method.grinders.map { it.id })
            assertEquals(made.grind, method.grinders.last().grind)
            val brewer = method.brewers.single()
            assertEquals(
                made.brewerId to TempControl.Adjustable,
                brewer.brewer.id to brewer.model.tempControl,
            )
            // The others can be chosen with the deleted grinder too, but not with the brewer.
            assertEquals(listOf(2, 2, 2), correction.methods.map { it.grinders.size })
            assertEquals(listOf(0, 0, 1), correction.methods.map { it.brewers.size })
        }

    @Test
    fun `given a brew with a deleted method when corrected then its results give the category`() =
        runTest {
            val made = brew(hour = 1, method = Method(MethodId("own"), "", MethodCategory.Other))
            brews = listOf(made)
            val start = loadedStart()
            fun category(brew: Brew) = start.toCorrect(brew).methods.last().method.category

            assertEquals(MethodCategory.Espresso, category(made.copy(yieldG = 36.0)))
            assertEquals(MethodCategory.Filter, category(made.copy(yieldG = null, waterG = 250.0)))
            assertEquals(MethodCategory.Filter, category(made.copy(yieldG = null)))
        }
}

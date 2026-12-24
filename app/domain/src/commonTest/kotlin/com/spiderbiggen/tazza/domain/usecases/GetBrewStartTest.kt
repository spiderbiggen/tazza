package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class GetEspressoStartTest {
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

    private var methods: Either<DomainError, List<Method>> = listOf(pourOver, espresso).right()
    private var grinders: Either<DomainError, List<UserGrinder>> = listOf(kitchen).right()
    private var brews: Either<DomainError, List<Brew>> = emptyList<Brew>().right()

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

    private var bags: Either<DomainError, List<Bag>> = emptyList<Bag>().right()
    private val firstBag = Bag(BagId("first"), bean.id)
    private val secondBag = Bag(BagId("second"), bean.id)

    private suspend fun start(id: BeanId = bean.id, bagId: BagId? = null) =
        GetEspressoStartFromRepositories(
                FakeBeans(listOf(bean).right()),
                object : MethodRepository {
                    override suspend fun getMethods() = methods

                    override suspend fun getOwnMethods() = emptyList<Method>().right()
                },
                object : GrinderRepository {
                    override suspend fun getModels() = listOf(model).right()

                    override suspend fun getOwnGrinders() = grinders

                    override suspend fun saveGrinder(grinder: UserGrinder) = Unit.right()

                    override suspend fun deleteGrinder(id: UserGrinderId) = Unit.right()

                    override suspend fun getReferences(id: UserGrinderId) =
                        emptyList<GrindReference>().right()
                },
                object : BrewRepository {
                    override suspend fun getBrews(beanId: BeanId?) = brews

                    override suspend fun saveBrew(brew: Brew) = Unit.right()
                },
                FakeBags(bags),
            )
            .invoke(id, bagId)

    private suspend fun loadedStart(bagId: BagId? = null) =
        assertIs<Either.Right<EspressoStart>>(start(bagId = bagId)).value

    @Test
    fun `given an earlier espresso when started then its grind and dose are used`() = runTest {
        brews = listOf(brew(hour = 2, setting = 13.0), brew(hour = 1, setting = 20.0)).right()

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
            EspressoStart("Bean bean", espresso.id, listOf(expected), kitchen.id),
            loadedStart(),
        )
    }

    @Test
    fun `given a calibration after the last brew when started then only the dose is used`() =
        runTest {
            grinders = listOf(kitchen.copy(calibratedAt = at(2))).right()
            brews = listOf(brew(hour = 1)).right()

            val grinder = loadedStart().grinders.single()

            assertNull(grinder.grind)
            assertEquals(18.0, grinder.doseG)
        }

    @Test
    fun `given a calibration before the last brew when started then its grind is used`() = runTest {
        grinders = listOf(kitchen.copy(calibratedAt = at(2))).right()
        brews = listOf(brew(hour = 2)).right()

        assertEquals(GrindSetting(14.0), loadedStart().grinders.single().grind)
    }

    @Test
    fun `given no espresso yet when started then grind and dose are empty`() = runTest {
        brews = listOf(brew(hour = 1, method = pourOver)).right()

        val start = loadedStart()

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
                    .right()

            val grinder = loadedStart().grinders.single()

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
                    .right()

            val grinder = loadedStart().grinders.single()

            assertEquals(GrindSetting(20.0) to 18.0, grinder.grind to grinder.doseG)
        }

    @Test
    fun `given only another bean was brewed since the calibration when started then its grind is used`() =
        runTest {
            grinders = listOf(kitchen.copy(calibratedAt = at(2))).right()
            brews =
                listOf(
                        brew(hour = 3, setting = 9.0, beanId = BeanId("other"), doseG = 17.0),
                        brew(hour = 1),
                    )
                    .right()

            val grinder = loadedStart().grinders.single()

            assertEquals(GrindSetting(9.0) to 18.0, grinder.grind to grinder.doseG)
        }

    @Test
    fun `given several grinders when only another bean was brewed then none is selected`() =
        runTest {
            grinders = listOf(kitchen, office).right()
            brews = listOf(brew(hour = 1, beanId = BeanId("other"))).right()

            assertNull(loadedStart().selectedGrinder)
        }

    @Test
    fun `given no grinder when started then none is selected`() = runTest {
        grinders = emptyList<UserGrinder>().right()

        val start = loadedStart()

        assertEquals(emptyList(), start.grinders)
        assertNull(start.selectedGrinder)
    }

    @Test
    fun `given several grinders when started then the latest used one is selected`() = runTest {
        grinders = listOf(kitchen, office).right()
        brews = listOf(brew(2, office, setting = 9.0), brew(1, kitchen)).right()

        val start = loadedStart()

        assertEquals(office.id, start.selectedGrinder)
        assertEquals(listOf("Kitchen", "Sage Pro"), start.grinders.map { it.name })
        assertEquals(listOf(14.0, 9.0), start.grinders.map { it.grind?.main })
    }

    @Test
    fun `given rated espressos on several grinders when started then each has its own nudge`() =
        runTest {
            grinders = listOf(kitchen, office).right()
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
                    .right()

            val (first, second) = loadedStart().grinders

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
            brews = listOf(brew(hour = 1, beanId = other, rating = BrewRating.Sour)).right()

            val grinder = loadedStart().grinders.single()

            assertEquals(GrindSetting(14.0), grinder.grind)
            assertNull(grinder.nudge)
        }

    @Test
    fun `given several unused grinders when started then none is selected`() = runTest {
        grinders = listOf(kitchen, office).right()

        assertNull(loadedStart().selectedGrinder)
    }

    @Test
    fun `given one part fails when started then its error is returned`() = runTest {
        assertEquals(DomainError.NotFound.left(), start(BeanId("gone")))
        grinders = DomainError.Unauthorized.left()
        assertEquals(DomainError.Unauthorized.left(), start())
        methods = listOf(pourOver).right()
        assertIs<DomainError.Unexpected>(start().leftOrNull())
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
                    .right()

            val start = loadedStart()

            assertEquals(listOf(secondBag) to secondBag.id, start.bags to start.selectedBag)
        }

    @Test
    fun `given two open bags when started then the last used one is selected`() = runTest {
        bags = listOf(firstBag, secondBag).right()
        assertNull(loadedStart().selectedBag)

        brews = listOf(brew(hour = 1).copy(bagId = secondBag.id)).right()
        assertEquals(secondBag.id, loadedStart().selectedBag)
    }

    @Test
    fun `given a chosen bag when started then it goes before the last used one`() = runTest {
        bags = listOf(firstBag, secondBag).right()
        brews = listOf(brew(hour = 1).copy(bagId = secondBag.id)).right()

        assertEquals(firstBag.id, loadedStart(firstBag.id).selectedBag)
    }

    @Test
    fun `given bags that fail to load when started then the error is returned`() = runTest {
        bags = DomainError.Unavailable().left()

        assertEquals(DomainError.Unavailable().left(), start())
    }

    private companion object {
        const val SECONDS_PER_HOUR = 3600L
    }
}

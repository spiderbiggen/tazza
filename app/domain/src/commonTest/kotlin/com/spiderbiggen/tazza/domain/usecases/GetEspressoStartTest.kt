package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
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

class GetEspressoStartTest {
    private val bean = bean("bean")
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val pourOver = Method(MethodId("pour-over"), "Pour-over", MethodCategory.Filter)
    private val model =
        GrinderModel(GrinderModelId("m1"), "Sage", "Pro", DialRange(1.0, 60.0, 1.0), fine = null)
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
    ) =
        Brew(
            id = BrewId("$hour"),
            brewedAt = at(hour),
            beanId = bean.id,
            grinderId = grinder.id,
            methodId = method.id,
            grind = GrindSetting(setting),
            doseG = 18.0,
            yieldG = 36.0,
        )

    private fun at(hour: Int) = Instant.fromEpochSeconds(hour * SECONDS_PER_HOUR)

    private suspend fun start(id: BeanId = bean.id) =
        GetEspressoStartFromRepositories(
                FakeBeans(listOf(bean).right()),
                object : MethodRepository {
                    override suspend fun getMethods() = methods
                },
                object : GrinderRepository {
                    override suspend fun getModels() = listOf(model).right()

                    override suspend fun getOwnGrinders() = grinders
                },
                object : BrewRepository {
                    override suspend fun getBrews(beanId: BeanId) = brews

                    override suspend fun saveBrew(brew: Brew) = Unit.right()
                },
            )
            .invoke(id)

    private suspend fun loadedStart() = assertIs<Either.Right<EspressoStart>>(start()).value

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
    fun `given no espresso with the bean when started then grind and dose are empty`() = runTest {
        brews = listOf(brew(hour = 1, method = pourOver)).right()

        val start = loadedStart()

        assertEquals(kitchen.id, start.selectedGrinder)
        assertNull(start.grinders.single().grind)
        assertNull(start.grinders.single().doseG)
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

    private companion object {
        const val SECONDS_PER_HOUR = 3600L
    }
}

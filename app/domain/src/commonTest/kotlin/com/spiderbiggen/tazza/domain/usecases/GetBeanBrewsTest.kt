package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanBrews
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
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class GetBeanBrewsTest {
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

    private var brews: Either<DomainError, List<Brew>> = listOf(sour).right()
    private var methods: Either<DomainError, List<Method>> = listOf(pourOver, espresso).right()
    private var models: Either<DomainError, List<GrinderModel>> = listOf(model).right()
    private var grinders: Either<DomainError, List<UserGrinder>> = listOf(kitchen, office).right()
    private val requested = mutableListOf<BeanId?>()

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

    private suspend fun load() =
        GetBeanBrewsFromRepositories(
                object : BrewRepository {
                    override suspend fun getBrews(beanId: BeanId?) = brews.also {
                        requested += beanId
                    }

                    override suspend fun saveBrew(brew: Brew) = Unit.right()

                    override suspend fun deleteBrew(id: BrewId) = Unit.right()
                },
                object : MethodRepository {
                    override suspend fun getMethods() = methods

                    override suspend fun getOwnMethods() = emptyList<Method>().right()

                    override suspend fun saveMethod(method: Method) = Unit.right()

                    override suspend fun deleteMethod(id: MethodId) = Unit.right()
                },
                object : GrinderRepository {
                    override suspend fun getModels() = models

                    override suspend fun getOwnGrinders() = grinders

                    override suspend fun saveGrinder(grinder: UserGrinder) = Unit.right()

                    override suspend fun deleteGrinder(id: UserGrinderId) = Unit.right()

                    override suspend fun getReferences(id: UserGrinderId) =
                        emptyList<GrindReference>().right()

                    override suspend fun saveReferences(
                        id: UserGrinderId,
                        references: List<GrindReference>,
                    ) = Unit.right()
                },
            )
            .invoke(beanId)

    /** What is loaded without the names of the methods, which most tests are not about. */
    private suspend fun loadWithoutNames() = load().map { it.copy(methodNames = emptyMap()) }

    @Test
    fun `given methods when loaded then their names come with the brews`() = runTest {
        val names = mapOf(pourOver.id to "Pour-over", espresso.id to "Espresso")
        assertEquals(names, load().getOrNull()?.methodNames)

        methods = DomainError.Unavailable().left()
        assertEquals(emptyMap(), load().getOrNull()?.methodNames)
    }

    @Test
    fun `given a rated espresso when loaded then its nudge comes with the brews`() = runTest {
        assertEquals(BeanBrews(listOf(sour), nudge).right(), loadWithoutNames())
        assertEquals(listOf<BeanId?>(beanId), requested)
    }

    @Test
    fun `given several grinders when loaded then the nudge is for the latest used one`() = runTest {
        val latest = brew(at = 2, office, espresso, setting = 9.0, BrewRating.Bitter)
        brews = listOf(latest, sour).right()

        val expected = GrindNudge(GrindSetting(9.0), BrewRating.Bitter, GrindSetting(10.0))
        assertEquals(expected, load().getOrNull()?.nudge)
    }

    @Test
    fun `given a newer brew with another method when loaded then the espresso counts`() = runTest {
        val filter = brew(at = 2, office, pourOver, setting = 40.0, BrewRating.Bitter)
        brews = listOf(filter, sour).right()

        assertEquals(BeanBrews(listOf(filter, sour), nudge).right(), loadWithoutNames())
    }

    @Test
    fun `given the latest grinder is no longer listed when loaded then there is no nudge`() =
        runTest {
            val gone = brew(at = 2, office, espresso, setting = 9.0, BrewRating.Sour)
            brews = listOf(gone, sour).right()
            grinders = listOf(kitchen).right()

            assertEquals(BeanBrews(listOf(gone, sour), nudge = null).right(), loadWithoutNames())
        }

    @Test
    fun `given no brews when loaded then there is no nudge`() = runTest {
        brews = emptyList<Brew>().right()

        assertEquals(BeanBrews(emptyList(), nudge = null).right(), loadWithoutNames())
    }

    @Test
    fun `given anything but the brews fails when loaded then only the nudge is missing`() =
        runTest {
            val failure = DomainError.Unavailable().left()
            val expected = BeanBrews(listOf(sour), nudge = null).right()

            methods = failure
            assertEquals(expected, loadWithoutNames())
            methods = listOf(espresso).right()
            models = failure
            assertEquals(expected, loadWithoutNames())
            models = listOf(model).right()
            grinders = failure
            assertEquals(expected, loadWithoutNames())
        }

    @Test
    fun `given the brews fail when loaded then their error is returned`() = runTest {
        brews = DomainError.Unauthorized.left()

        assertEquals(DomainError.Unauthorized.left(), load())
    }
}

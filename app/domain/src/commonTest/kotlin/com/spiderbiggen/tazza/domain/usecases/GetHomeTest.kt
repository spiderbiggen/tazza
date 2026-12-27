package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class GetHomeTest {
    private val time = Instant.parse("2026-12-22T08:00:00Z")
    private val beans = listOf(bean("a"))
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val moka = Method(MethodId("moka"), "Moka pot", MethodCategory.Other)
    private val model =
        GrinderModel(
            GrinderModelId("m"),
            "Sage",
            "Grinder",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val grinder = UserGrinder(UserGrinderId("g"), model.id, null, null)
    private val reference = GrindReference(espresso.id, GrindSetting(12.0), time)
    private val open = Bag(BagId("open"), BeanId("a"), weightG = 250.0)
    private val finished = open.copy(id = BagId("done"), finishedOn = LocalDate(2026, 12, 1))

    private fun brew(id: String, method: MethodId) =
        Brew(
            BrewId(id),
            time,
            BeanId("a"),
            grinder.id,
            method,
            GrindSetting(14.0),
            18.0,
            bagId = open.id,
        )

    private var references: Either<DomainError, List<GrindReference>> = listOf(reference).right()
    private val brews =
        listOf(
            brew("4", espresso.id),
            brew("3", moka.id),
            brew("2", MethodId("deleted")),
            brew("1", espresso.id),
        )

    private suspend fun load(): Either<DomainError, Home> {
        val grinders =
            object : GrinderRepository {
                override suspend fun getModels() = listOf(model).right()

                override suspend fun getOwnGrinders() = listOf(grinder).right()

                override suspend fun saveGrinder(grinder: UserGrinder) = Unit.right()

                override suspend fun deleteGrinder(id: UserGrinderId) = Unit.right()

                override suspend fun getReferences(id: UserGrinderId) = references

                override suspend fun saveReferences(
                    id: UserGrinderId,
                    references: List<GrindReference>,
                ) = Unit.right()
            }
        val brewing =
            Brewing(
                FakeBags(listOf(open, finished).right()),
                object : BrewRepository {
                    override suspend fun getBrews(beanId: BeanId?) = brews.right()

                    override suspend fun saveBrew(brew: Brew) = Unit.right()

                    override suspend fun deleteBrew(id: BrewId) = Unit.right()
                },
                object : MethodRepository {
                    override suspend fun getMethods() = listOf(espresso).right()

                    override suspend fun getOwnMethods() = listOf(moka).right()

                    override suspend fun saveMethod(method: Method) = Unit.right()

                    override suspend fun deleteMethod(id: MethodId) = Unit.right()
                },
                NoRecipes,
            )
        return GetHomeFromRepositories(
            brewing,
            grinders,
            GetBeans { beans.map { BeanWithRoaster(it, null) }.right() },
            GetGear { Gear(listOf(OwnGrinder(grinder, model)), emptyList()).right() },
        )()
    }

    @Test
    fun `given data when loaded then it is joined and only open bags and three brews are shown`() =
        runTest {
            val home = load().getOrNull()

            assertEquals(listOf(open.id to 178.0), home?.bags?.map { it.bag.id to it.gramsLeft })
            assertEquals(listOf(espresso, moka), home?.methods)
            assertEquals(mapOf(grinder.id to listOf(reference)), home?.references)
            assertEquals(4, home?.brews?.size)
            assertEquals(
                listOf("4" to "Espresso", "3" to "Moka pot", "2" to null),
                home?.recent?.map { it.brew.id.value to it.methodName },
            )
        }

    @Test
    fun `given a failure when loaded then it is returned`() = runTest {
        val error = DomainError.Unavailable()
        references = error.left()

        assertEquals(error, load().leftOrNull())
    }
}

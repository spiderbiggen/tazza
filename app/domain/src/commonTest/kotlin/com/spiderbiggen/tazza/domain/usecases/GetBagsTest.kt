package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagDetail
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BagOverview
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

/** The overview of all bags, and one bag. */
class GetBagsTest {
    private val bean = BeanWithRoaster(bean("a"), "Kiln & Co")
    private val other = BeanWithRoaster(bean("b"), null)
    private val open = Bag(BagId("open"), bean.bean.id, weightG = 250.0)
    private val first = open.copy(id = BagId("first"), finishedOn = LocalDate(2026, 11, 1))
    private val second = open.copy(id = BagId("second"), finishedOn = LocalDate(2026, 12, 1))

    private var bags: Either<DomainError, List<Bag>> = listOf(open, second, first).right()
    private var brews: Either<DomainError, List<Brew>> = emptyList<Brew>().right()
    private var beans: Either<DomainError, List<BeanWithRoaster>> = listOf(bean, other).right()

    private var home: Either<DomainError, Home> = DomainError.Unavailable().left()

    private val brewLog =
        object : BrewRepository {
            override suspend fun getBrews(beanId: BeanId?) = brews

            override suspend fun saveBrew(brew: Brew) = Unit.right()

            override suspend fun deleteBrew(id: BrewId) = Unit.right()
        }

    private fun brew(bag: Bag?, score: Int? = null, doseG: Double = 18.0) =
        Brew(
            id = BrewId("brew"),
            brewedAt = Instant.fromEpochSeconds(0),
            beanId = bean.bean.id,
            grinderId = UserGrinderId("grinder"),
            methodId = MethodId("method"),
            grind = GrindSetting(14.0),
            doseG = doseG,
            score = score,
            bagId = bag?.id,
        )

    private suspend fun overview() =
        GetBagsFromRepositories(FakeBags(bags), brewLog) { beans }.invoke()

    private suspend fun loaded() = assertIs<Either.Right<Bags>>(overview()).value

    private suspend fun detail(id: BagId) =
        GetBagDetailFromRepositories(
                FakeBags(bags),
                { id ->
                    beans.map { all ->
                        BeanDetail(all.first { it.bean.id == id }.bean, null, listOf())
                    }
                },
                { brews.map { BeanBrews(it, null) } },
                { home },
            )
            .invoke(id)

    @Test
    fun `given brews from a bag when loaded then only those count towards it`() = runTest {
        brews = listOf(brew(open, 5), brew(open), brew(null, 1), brew(first, 2)).right()

        assertEquals(listOf(BagOverview(open, bean, 214.0, 2, listOf(5))), loaded().open)
    }

    @Test
    fun `given finished bags when loaded then they are one group per bean`() = runTest {
        val another = second.copy(id = BagId("another"), beanId = other.bean.id)
        bags = listOf(second, another, first).right()
        brews = listOf(brew(first, 5), brew(first, 4), brew(second, 3)).right()

        val finished = loaded().finished

        assertEquals(listOf(bean, other), finished.map { it.bean })
        assertEquals(listOf(second, first), finished.first().bags.map { it.bag })
        assertEquals(3 to 4, finished.first().run { brewCount to averageScore })
        assertEquals(listOf(3, 5), finished.first().bags.map { it.averageScore })
        assertNull(finished.last().averageScore)
    }

    @Test
    fun `given a failure of either request when loaded then it is returned`() = runTest {
        val error = DomainError.Unavailable().left()
        bags = error
        assertEquals(error, overview())

        bags = listOf(open).right()
        brews = error
        assertEquals(error, overview())

        brews = emptyList<Brew>().right()
        beans = error
        assertEquals(error, overview())
    }

    @Test
    fun `given brews of the bean when one bag is loaded then its rest and brews left are there`() =
        runTest {
            brews = listOf(brew(null, doseG = 20.0), brew(open, doseG = 31.0)).right()

            val detail = assertIs<Either.Right<BagDetail>>(detail(open.id)).value

            assertEquals(219.0 to 10, detail.gramsLeft to detail.brewsLeft)
            assertEquals(2, detail.brews.brews.size)
        }

    @Test
    fun `given recipes when one bag is loaded then they are there unless it is finished`() =
        runTest {
            val method = Method(MethodId("method"), "Espresso", MethodCategory.Espresso)
            val recipe =
                Recipe(RecipeId("r"), "Shot", method.id, 18.0, 36.0, Instant.fromEpochSeconds(0))
            val overview = BagOverview(open, bean, null, 0, emptyList())
            assertEquals(emptyList(), detail(open.id).getOrNull()?.recipes)

            home =
                Home(
                        listOf(overview),
                        listOf(method),
                        Gear(emptyList(), emptyList()),
                        recipes = listOf(recipe),
                    )
                    .right()

            assertEquals(listOf(recipe), detail(open.id).getOrNull()?.recipes?.map { it.recipe })
            assertEquals(emptyList(), detail(first.id).getOrNull()?.recipes)
        }

    @Test
    fun `given no brews or no weight when one bag is loaded then the brews left are not known`() =
        runTest {
            assertNull(detail(open.id).getOrNull()?.brewsLeft)

            bags = listOf(open.copy(weightG = null)).right()
            brews = listOf(brew(open)).right()
            assertNull(detail(open.id).getOrNull()?.brewsLeft)
        }

    @Test
    fun `given a missing bag or a failure when one bag is loaded then the error is returned`() =
        runTest {
            assertEquals(DomainError.NotFound.left(), detail(BagId("gone")))

            brews = DomainError.Unauthorized.left()
            assertEquals(DomainError.Unauthorized.left(), detail(open.id))
        }
}

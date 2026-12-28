package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BagOverview
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

/** The overview of all bags, and one bag. */
class ObserveBagsTest {
    private val bean = BeanWithRoaster(bean("a", "r"), "Kiln & Co")
    private val other = BeanWithRoaster(bean("b"), null)
    private val open = Bag(BagId("open"), bean.bean.id, weightG = 250.0)
    private val first = open.copy(id = BagId("first"), finishedOn = LocalDate(2026, 11, 1))
    private val second = open.copy(id = BagId("second"), finishedOn = LocalDate(2026, 12, 1))

    private val data = FakeData()
    private var bags by data.bags.rows
    private var brews by data.brews.rows
    private var beans by data.beans.rows

    init {
        bags = listOf(open, second, first)
        beans = listOf(bean.bean, other.bean)
        data.roasters.rows.value = Stored(listOf(roaster("r", "Kiln & Co")), isComplete = true)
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

    private suspend fun overview() = data.observeBags().first()

    private suspend fun observed(id: BagId) = data.observeBagDetail(id).first()

    private suspend fun detail(id: BagId) = assertNotNull(observed(id).value)

    @Test
    fun `given brews from a bag when observed then only those count towards it`() = runTest {
        brews = listOf(brew(open, 5), brew(open), brew(null, 1), brew(first, 2))

        assertEquals(
            listOf(BagOverview(open, bean, 214.0, 2, listOf(5))),
            overview().value.open,
        )
    }

    @Test
    fun `given finished bags when observed then they are one group per bean`() = runTest {
        val another = second.copy(id = BagId("another"), beanId = other.bean.id)
        bags = listOf(second, another, first)
        brews = listOf(brew(first, 5), brew(first, 4), brew(second, 3))

        val finished = overview().value.finished

        assertEquals(listOf(bean, other), finished.map { it.bean })
        assertEquals(listOf(second, first), finished.first().bags.map { it.bag })
        assertEquals(3 to 4, finished.first().run { brewCount to averageScore })
        assertEquals(listOf(3, 5), finished.first().bags.map { it.averageScore })
        assertNull(finished.last().averageScore)
    }

    @Test
    fun `given bags or brews that were not loaded when observed then it is not complete`() =
        runTest {
            data.beans.rows.forget()
            assertEquals(true, overview().isComplete)

            data.bags.rows.forget()
            assertEquals(false, overview().isComplete)

            bags = listOf(open)
            data.brews.rows.forget()
            assertEquals(false, overview().isComplete)
        }

    @Test
    fun `given a bag whose bean is not there yet when it arrives then the bag does too`() =
        runTest {
            beans = emptyList()
            data.beans.rows.forget()
            assertEquals(emptyList(), overview().value.open)
            assertEquals(Stored(null, isComplete = false), observed(open.id))

            beans = listOf(bean.bean)

            assertEquals(listOf(open), overview().value.open.map { it.bag })
            assertEquals(open, detail(open.id).bag)
        }

    @Test
    fun `given brews of the bean when one bag is observed then its rest and brews left are there`() =
        runTest {
            brews = listOf(brew(null, doseG = 20.0), brew(open, doseG = 31.0))

            val detail = detail(open.id)

            assertEquals(219.0 to 10, detail.gramsLeft to detail.brewsLeft)
            assertEquals(2, detail.brews.brews.size)
        }

    @Test
    fun `given recipes when one bag is observed then they are there unless it is finished`() =
        runTest {
            val method = Method(MethodId("method"), "Espresso", MethodCategory.Espresso)
            val recipe =
                Recipe(RecipeId("r"), "Shot", method.id, 18.0, 36.0, Instant.fromEpochSeconds(0))
            data.methods.builtIn.value = Stored(listOf(method), isComplete = true)
            data.recipes.rows.value = Stored(listOf(recipe), isComplete = false)
            assertEquals(emptyList(), detail(open.id).recipes)

            data.recipes.rows.value = Stored(listOf(recipe), isComplete = true)

            assertEquals(listOf(recipe), detail(open.id).recipes.map { it.recipe })
            assertEquals(emptyList(), detail(first.id).recipes)
        }

    @Test
    fun `given no brews or no weight when one bag is observed then the brews left are not known`() =
        runTest {
            assertNull(detail(open.id).brewsLeft)

            bags = listOf(open.copy(weightG = null))
            brews = listOf(brew(open))
            assertNull(detail(open.id).brewsLeft)
        }

    @Test
    fun `given a missing bag when it is observed then it is only gone with all bags there`() =
        runTest {
            assertEquals(Stored(null, isComplete = true), observed(BagId("gone")))

            data.bags.rows.forget()
            assertEquals(Stored(null, isComplete = false), observed(BagId("gone")))
        }

    @Test
    fun `given brews that were not loaded when one bag is observed then it is not complete`() =
        runTest {
            data.brews.rows.forget()

            assertEquals(false, observed(open.id).isComplete)
        }
}

package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class ObserveHomeTest {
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

    private val data = FakeData()
    private var bags by data.bags.rows
    private var beanRows by data.beans.rows

    init {
        bags = listOf(open, finished)
        beanRows = beans
        data.brews.rows.value =
            Stored(
                listOf(
                    brew("4", espresso.id),
                    brew("3", moka.id),
                    brew("2", MethodId("deleted")),
                    brew("1", espresso.id),
                ),
                isComplete = true,
            )
        data.methods.builtIn.value = Stored(listOf(espresso), isComplete = true)
        data.methods.own.value = Stored(listOf(moka), isComplete = true)
        data.grinders.models.value = Stored(listOf(model), isComplete = true)
        data.grinders.own.value = Stored(listOf(grinder), isComplete = true)
        data.grinders.references.value =
            Stored(mapOf(grinder.id to listOf(reference)), isComplete = true)
    }

    private suspend fun observed() = data.observeHome().first()

    @Test
    fun `given data when observed then it is joined and only open bags and three brews are shown`() =
        runTest {
            val home = observed().value

            assertEquals(listOf(open.id to 178.0), home.bags.map { it.bag.id to it.gramsLeft })
            assertEquals(listOf(espresso, moka), home.methods)
            assertEquals(mapOf(grinder.id to listOf(reference)), home.references)
            assertEquals(4, home.brews.size)
            assertEquals(
                listOf("4" to "Espresso", "3" to "Moka pot", "2" to null),
                home.recent.map { it.brew.id.value to it.methodName },
            )
        }

    @Test
    fun `given a bag whose bean is not there yet when it arrives then the bag does too`() =
        runTest {
            beanRows = emptyList()
            data.beans.rows.forget()
            assertEquals(emptyList(), observed().value.bags)

            beanRows = beans

            assertEquals(listOf(open), observed().value.bags.map { it.bag })
        }

    @Test
    fun `given only the user's own rows when observed then it is complete`() = runTest {
        data.beans.rows.forget()
        data.grinders.models.forget()
        assertEquals(true, observed().isComplete)

        data.grinders.references.forget()
        assertEquals(false, observed().isComplete)
    }
}

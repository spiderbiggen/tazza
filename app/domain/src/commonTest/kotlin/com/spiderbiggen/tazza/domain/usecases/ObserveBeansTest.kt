package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Stored
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ObserveBeansTest {
    private val data = FakeData()
    private var beans by data.beans.rows
    private var roasters by data.roasters.rows
    private val kiln = roaster("r1", "Kiln & Co")

    private suspend fun observed() = data.observeBeans().first()

    @Test
    fun `given beans with roasters when observed then names are joined and the order is kept`() =
        runTest {
            beans = listOf(bean("2", "r1"), bean("1", "r2"))
            roasters = listOf(roaster("r2", "Nordlys"), kiln)

            val expected =
                listOf(BeanWithRoaster(beans[0], "Kiln & Co"), BeanWithRoaster(beans[1], "Nordlys"))
            assertEquals(Stored(expected, isComplete = true), observed())
        }

    @Test
    fun `given a bean without a roaster or with an unknown one when observed then the name is null`() =
        runTest {
            beans = listOf(bean("1"), bean("2", "gone"))
            roasters = listOf(kiln)

            assertEquals(beans.map { BeanWithRoaster(it, null) }, observed().value)
        }

    @Test
    fun `given only a part of the beans when observed then it is not complete`() = runTest {
        beans = listOf(bean("1"))
        data.roasters.rows.forget()
        assertEquals(true, observed().isComplete)

        data.beans.rows.forget()

        assertEquals(Stored(listOf(BeanWithRoaster(bean("1"), null)), false), observed())
    }
}

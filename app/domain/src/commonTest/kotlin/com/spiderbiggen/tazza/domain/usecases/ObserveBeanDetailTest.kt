package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.Stored
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ObserveBeanDetailTest {
    private val data = FakeData()
    private val bean = bean("1", "r1", tags = listOf("sweet", "fruity"))
    private val fruity = FlavorTag(FlavorTagId("fruity"), "Fruity")
    private val sweet = FlavorTag(FlavorTagId("sweet"), "Sweet")
    private var beans by data.beans.rows
    private var roasters by data.roasters.rows
    private var tags by data.flavorTags.rows

    init {
        beans = listOf(bean)
        roasters = listOf(roaster("r1", "Kiln & Co"))
        tags = listOf(fruity, sweet)
    }

    private suspend fun observed(id: BeanId = bean.id) = data.observeBeanDetail(id).first()

    @Test
    fun `given a whole bean when observed then names are resolved in the bean's order`() = runTest {
        assertEquals(BeanDetail(bean, "Kiln & Co", listOf("Sweet", "Fruity")), observed().value)
    }

    @Test
    fun `given a bean that is not there when observed then it is only gone with all beans there`() =
        runTest {
            assertEquals(Stored(null, isComplete = true), observed(BeanId("gone")))

            data.beans.rows.forget()

            assertEquals(Stored(null, isComplete = false), observed(BeanId("gone")))
        }

    @Test
    fun `given not all beans when one that is there is observed then it is complete`() = runTest {
        data.beans.rows.forget()

        assertEquals(true, observed().isComplete)
    }

    @Test
    fun `given no roaster or tag when observed then only that name is missing`() = runTest {
        roasters = emptyList()
        assertEquals(BeanDetail(bean, null, listOf("Sweet", "Fruity")), observed().value)

        tags = listOf(fruity)
        assertEquals(BeanDetail(bean, null, listOf("Fruity")), observed().value)
    }
}

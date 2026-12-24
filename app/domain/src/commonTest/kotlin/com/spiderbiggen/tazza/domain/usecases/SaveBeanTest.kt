package com.spiderbiggen.tazza.domain.usecases

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RoasterId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SaveBeanTest {
    private val beans = FakeBeans(emptyList<Nothing>().right())
    private val roasters = FakeRoasters { emptyList<Nothing>().right() }
    private val saveBean = SaveBeanToRepositories(beans, roasters)
    private val nordlys = roaster("new", "Nordlys")
    private val failure = DomainError.Unavailable().left()

    @Test
    fun `given no roaster when saved then only the bean is stored`() = runTest {
        assertEquals(Unit.right(), saveBean(bean("1"), null))

        assertEquals(listOf(bean("1")), beans.saved)
        assertEquals(emptyList(), roasters.saved)
    }

    @Test
    fun `given an existing roaster when saved then the bean keeps it and it is not stored`() =
        runTest {
            saveBean(bean("1", "r1"), null)

            assertEquals(RoasterId("r1"), beans.saved.single().roasterId)
            assertEquals(emptyList(), roasters.saved)
        }

    @Test
    fun `given a new roaster when saved then it is stored and the bean refers to it`() = runTest {
        saveBean(bean("1"), nordlys)

        assertEquals(listOf(nordlys), roasters.saved)
        assertEquals(listOf(bean("1", "new")), beans.saved)
    }

    @Test
    fun `given the roaster fails when saved then the bean is not sent`() = runTest {
        roasters.saveResult = failure

        assertEquals(failure, saveBean(bean("1"), nordlys))

        assertEquals(emptyList(), beans.saved)
    }

    @Test
    fun `given the bean failed when saved again then both are sent with the same ids`() = runTest {
        beans.saveResult = failure
        assertEquals(failure, saveBean(bean("1"), nordlys))

        beans.saveResult = Unit.right()
        assertEquals(Unit.right(), saveBean(bean("1"), nordlys))

        assertEquals(listOf(nordlys, nordlys), roasters.saved)
        assertEquals(listOf(bean("1", "new"), bean("1", "new")), beans.saved)
    }
}

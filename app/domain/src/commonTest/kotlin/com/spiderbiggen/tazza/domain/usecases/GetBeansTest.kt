package com.spiderbiggen.tazza.domain.usecases

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.DomainError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest

class GetBeansTest {
    private val kiln = roaster("r1", "Kiln & Co")

    @Test
    fun `given beans with roasters when loaded then names are joined and the order is kept`() =
        runTest {
            val beans = listOf(bean("2", "r1"), bean("1", "r2"))
            val useCase =
                GetBeansFromRepositories(
                    FakeBeans(beans.right()),
                    FakeRoasters { listOf(roaster("r2", "Nordlys"), kiln).right() },
                )

            val expected =
                listOf(BeanWithRoaster(beans[0], "Kiln & Co"), BeanWithRoaster(beans[1], "Nordlys"))
            assertEquals(expected.right(), useCase())
        }

    @Test
    fun `given a bean without a roaster or with an unknown one when loaded then the name is null`() =
        runTest {
            val beans = listOf(bean("1"), bean("2", "gone"))
            val useCase =
                GetBeansFromRepositories(
                    FakeBeans(beans.right()),
                    FakeRoasters { listOf(kiln).right() },
                )

            assertEquals(beans.map { BeanWithRoaster(it, null) }.right(), useCase())
        }

    @Test
    fun `given the roasters fail when loaded then beans are returned without names`() = runTest {
        val bean = bean("1", "r1")
        val useCase =
            GetBeansFromRepositories(
                FakeBeans(listOf(bean).right()),
                FakeRoasters { DomainError.Unavailable().left() },
            )

        assertEquals(listOf(BeanWithRoaster(bean, null)).right(), useCase())
    }

    @Test
    fun `given the beans fail when loaded then the error is returned without awaiting roasters`() =
        runTest {
            val useCase =
                GetBeansFromRepositories(
                    FakeBeans(DomainError.Unavailable().left()),
                    FakeRoasters { awaitCancellation() },
                )

            assertEquals(DomainError.Unavailable().left(), useCase())
        }
}

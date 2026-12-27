package com.spiderbiggen.tazza.domain.usecases

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GetBeanDetailTest {
    private val bean = bean("1", "r1", tags = listOf("sweet", "fruity"))
    private val beans = FakeBeans(listOf(bean).right())
    private val roasters = FakeRoasters { listOf(roaster("r1", "Kiln & Co")).right() }
    private val fruity = FlavorTag(FlavorTagId("fruity"), "Fruity")
    private val sweet = FlavorTag(FlavorTagId("sweet"), "Sweet")
    private val tags = FakeFlavorTags(listOf(fruity, sweet).right())

    @Test
    fun `given a complete bean when loaded then names are resolved in the bean's order`() =
        runTest {
            val result = GetBeanDetailFromRepositories(beans, roasters, tags)(bean.id)

            assertEquals(BeanDetail(bean, "Kiln & Co", listOf("Sweet", "Fruity")).right(), result)
        }

    @Test
    fun `given a bean that does not exist when loaded then not found is returned`() = runTest {
        val result = GetBeanDetailFromRepositories(beans, roasters, tags)(BeanId("gone"))

        assertEquals(DomainError.NotFound.left(), result)
    }

    @Test
    fun `given the roaster fails when loaded then only the roaster name is missing`() = runTest {
        val failing = FakeRoasters { DomainError.Unavailable().left() }

        val result = GetBeanDetailFromRepositories(beans, failing, tags)(bean.id)

        assertEquals(BeanDetail(bean, null, listOf("Sweet", "Fruity")).right(), result)
    }

    @Test
    fun `given the flavour tags fail when loaded then only the tags are missing`() = runTest {
        val failing = FakeFlavorTags(DomainError.Unavailable().left())

        val result = GetBeanDetailFromRepositories(beans, roasters, failing)(bean.id)

        assertEquals(BeanDetail(bean, "Kiln & Co", emptyList()).right(), result)
    }

    @Test
    fun `given an unknown tag when loaded then it is left out`() = runTest {
        val result =
            GetBeanDetailFromRepositories(beans, roasters, FakeFlavorTags(listOf(fruity).right()))(
                bean.id
            )

        assertEquals(BeanDetail(bean, "Kiln & Co", listOf("Fruity")).right(), result)
    }
}

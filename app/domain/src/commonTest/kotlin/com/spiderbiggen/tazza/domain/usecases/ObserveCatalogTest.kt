package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.TempControl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ObserveCatalogTest {
    private val kiln = roaster("r1", "Kiln & Co")
    private val grinder =
        GrinderModel(
            GrinderModelId("smart"),
            "Sage",
            "Smart",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val brewer =
        BrewerModel(
            BrewerModelId("v60"),
            "Hario",
            "V60",
            MethodCategory.Filter,
            TempControl.Adjustable,
        )
    private val fruity = FlavorTag(FlavorTagId("fruity"), "Fruity")
    private val bean = bean("1", "r1")
    private val complete =
        Catalog(
            listOf(BeanWithRoaster(bean, "Kiln & Co")),
            listOf(kiln),
            listOf(grinder),
            listOf(brewer),
            listOf(fruity),
        )
    private val data = FakeData()

    init {
        data.beans.rows.value = Stored(listOf(bean), isComplete = true)
        data.roasters.rows.value = Stored(listOf(kiln), isComplete = true)
        data.grinders.models.value = Stored(listOf(grinder), isComplete = true)
        data.brewers.models.value = Stored(listOf(brewer), isComplete = true)
        data.flavorTags.rows.value = Stored(listOf(fruity), isComplete = true)
    }

    private suspend fun observed() = data.observeCatalog().first()

    @Test
    fun `given everything when observed then the catalog is complete`() = runTest {
        assertEquals(Stored(complete, isComplete = true), observed())
    }

    @Test
    fun `given a part that was not loaded when observed then the rest is there and it says so`() =
        runTest {
            data.roasters.rows.value = Stored(emptyList(), isComplete = false)
            val withoutRoasters =
                complete.copy(
                    beans = listOf(BeanWithRoaster(bean, null)),
                    roasters = emptyList(),
                    isIncomplete = true,
                )
            assertEquals(Stored(withoutRoasters, isComplete = false), observed())

            data.roasters.rows.value = Stored(listOf(kiln), isComplete = true)
            data.grinders.models.forget()
            assertEquals(Stored(complete.copy(isIncomplete = true), false), observed())
        }

    @Test
    fun `given no flavour tags when observed then no row is missing`() = runTest {
        data.flavorTags.rows.value = Stored(emptyList(), isComplete = false)

        assertEquals(Stored(complete.copy(flavorTags = emptyList()), true), observed())
    }

    @Test
    fun `given no beans when observed then there is only a catalog once they were loaded`() =
        runTest {
            data.beans.rows.value = Stored(emptyList(), isComplete = false)
            assertEquals(Stored(null, isComplete = false), observed())

            data.beans.rows.value = Stored(emptyList(), isComplete = true)
            assertEquals(Stored(complete.copy(beans = emptyList()), true), observed())
        }
}

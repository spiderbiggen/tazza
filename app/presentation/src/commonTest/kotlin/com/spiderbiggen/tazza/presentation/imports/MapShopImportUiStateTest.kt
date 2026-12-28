package com.spiderbiggen.tazza.presentation.imports

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopProduct
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.sampleShop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet

class MapShopImportUiStateTest {
    private val map = MapShopImportUiState()
    private val filled = FilledFields(hasAddress = true, hasRoasterName = true)

    private fun read(
        selection: ShopSelection = ShopSelection(),
        request: ImportRequest = ImportRequest.Idle,
        shop: ShopImport = sampleShop,
    ) = map(shop, selection, filled, request)

    @Test
    fun `given no input when mapped then it is the initial state`() {
        assertEquals(
            ShopImportUiState(),
            map(null, ShopSelection(), FilledFields(), ImportRequest.Idle),
        )
    }

    @Test
    fun `given other products when they are shown then they come after the coffees`() {
        val (coffees, others) = sampleShop.products.partition { it.isCoffee }

        assertEquals(coffees, read().products.map { it.product })
        val shown = read(ShopSelection(showsOther = true))
        assertEquals(coffees + others, shown.products.map { it.product })
        assertEquals(others.size, shown.otherCount)
    }

    @Test
    fun `given a chosen bean when mapped then only those outside the catalog can be toggled`() {
        val state = read(ShopSelection(persistentSetOf(completeBean.id)))

        assertTrue(state.canAdd)
        assertEquals(
            listOf(completeBean.id),
            state.products.filter { it.isChosen }.map { it.product.bean.id },
        )
        state.products.forEach { assertEquals(!it.product.isInCatalog, it.canToggle) }
    }

    @Test
    fun `given a running or finished request when mapped then nothing can be changed`() {
        val chosen = ShopSelection(persistentSetOf(completeBean.id))
        listOf(ImportRequest.Reading, ImportRequest.Adding, ImportRequest.Done)
            .map { read(chosen, it) }
            .forEach { state ->
                assertFalse(state.canRead || state.canEdit || state.canAdd)
                assertTrue(state.products.none { it.canToggle })
            }
    }

    @Test
    fun `given the most beans when chosen then only those can be toggled`() {
        val products =
            List(MAX_CHOSEN + 1) {
                val bean = completeBean.copy(id = BeanId("$it"))
                ShopProduct(bean, isCoffee = true, isInCatalog = false)
            }
        val chosen = products.take(MAX_CHOSEN).map { it.bean.id }.toPersistentSet()
        val state = read(ShopSelection(chosen), shop = sampleShop.copy(products = products))

        assertEquals(
            chosen,
            state.products.filter { it.canToggle }.map { it.product.bean.id }.toSet(),
        )
        assertTrue(state.all.isEmpty())
    }
}

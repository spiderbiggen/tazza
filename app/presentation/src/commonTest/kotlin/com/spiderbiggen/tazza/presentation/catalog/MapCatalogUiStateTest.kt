package com.spiderbiggen.tazza.presentation.catalog

import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Catalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class MapCatalogUiStateTest {
    private val map = MapCatalogUiState()

    @Test
    fun `given filters for beans when mapped then only those can be cleared`() {
        val beans = CatalogSelection("guji", CatalogType.Beans)
        val loaded = LoadedCatalog(Catalog()).right()

        assertEquals(
            listOf(false, true),
            listOf(beans, beans.copy(process = "Washed")).map {
                val content = map(it, loaded, PersonalPart()).content
                assertIs<CatalogContent.Loaded>(content).hasBeanFilter
            },
        )
    }

    @Test
    fun `given no catalog yet when mapped then the selection is there`() {
        val selection = CatalogSelection("guji")

        assertEquals(CatalogUiState(selection), map(selection, null, PersonalPart()))
    }
}

package com.spiderbiggen.tazza.presentation.catalog

import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapCatalogFormUiStateTest {
    private val map = MapCatalogFormUiState()
    private val new = CatalogFormKey(CatalogKind.Roaster, "id", isNew = true)
    private val filled = CatalogForm(mapOf(CatalogField.Name to "Nordlys"))

    @Test
    fun `given a complete form when a logo is uploading or it is sent then it cannot be saved`() {
        assertTrue(map(new, filled, FormProgress()).canSave)
        assertFalse(map(new, CatalogForm(), FormProgress()).canSave)

        val uploading = map(new, filled, FormProgress(photo = PhotoStatus.Uploading))
        assertTrue(uploading.canEdit)
        assertFalse(uploading.canSave)

        val sent = map(new, filled, FormProgress(status = SendStatus.Done))
        assertTrue(sent.isDone)
        assertFalse(sent.canEdit || sent.canSave)
    }

    @Test
    fun `given an existing row when its values are not there then there is no form`() {
        val existing = new.copy(isNew = false)

        assertFalse(map(existing, filled, FormProgress()).hasForm)
        assertTrue(map(existing, filled.copy(isStarted = true), FormProgress()).hasForm)
    }
}

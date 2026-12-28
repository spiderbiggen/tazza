package com.spiderbiggen.tazza.presentation.beans

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import com.spiderbiggen.tazza.presentation.preview.sampleBeanForm
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapBeanFormUiStateTest {
    private val map = MapBeanFormUiState()
    private val filled = sampleBeanForm
    private val options = BeanFormOptions()

    @Test
    fun `given a complete form when a photo is uploading or it is sent then it cannot be saved`() {
        assertTrue(map(BeanFormKey(), filled, options, FormProgress()).canSave)
        assertFalse(map(BeanFormKey(), BeanForm(), options, FormProgress()).canSave)

        val uploading = FormProgress(photo = PhotoStatus.Uploading)
        val waiting = map(BeanFormKey(), filled, options, uploading)
        assertTrue(waiting.canEdit)
        assertFalse(waiting.canSave)

        val sent = map(BeanFormKey(), filled, options, FormProgress(status = SendStatus.Sending))
        assertFalse(sent.canEdit || sent.canSave)
    }

    @Test
    fun `given an existing bean when its values are not there then there is no form`() {
        val key = BeanFormKey(BeanId("id"))
        val waiting = map(key, filled.copy(isStarted = false), options, FormProgress())
        assertFalse(waiting.hasForm || waiting.canEdit || waiting.canSave)

        assertTrue(map(key, filled.copy(isStarted = true), options, FormProgress()).hasForm)
    }
}

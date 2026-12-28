package com.spiderbiggen.tazza.presentation.gear

import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.preview.sampleGearModels
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapGearFormUiStateTest {
    private val map = MapGearFormUiState()
    private val new = GearFormKey(GearKind.Grinder, "id", isNew = true)
    private val models = Choices.Loaded(sampleGearModels)

    @Test
    fun `given a new grinder when a model is chosen then it can be saved once`() {
        val chosen = GearForm("smart")

        assertFalse(map(new, GearForm(), models, null, SendStatus.Idle).canSave)
        assertTrue(map(new, chosen, models, null, SendStatus.Idle).canSave)
        val sent = map(new, chosen, models, null, SendStatus.Sending)
        assertFalse(sent.canEdit || sent.canSave)
    }

    @Test
    fun `given existing gear when it is not loaded then there is no form`() {
        val existing = new.copy(isNew = false)

        assertFalse(map(existing, GearForm(), Choices.Loading, null, SendStatus.Idle).hasForm)
        assertTrue(map(existing, GearForm(), models, null, SendStatus.Idle).hasForm)
        assertTrue(map(new, GearForm(), Choices.Loading, null, SendStatus.Idle).hasForm)
    }
}

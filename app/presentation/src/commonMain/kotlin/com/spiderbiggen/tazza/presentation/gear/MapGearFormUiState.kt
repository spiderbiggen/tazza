package com.spiderbiggen.tazza.presentation.gear

import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import kotlin.time.Instant

/** Works out what the gear form shows. */
internal class MapGearFormUiState {
    operator fun invoke(
        key: GearFormKey,
        form: GearForm,
        models: Choices<GearModel>,
        calibratedAt: Instant?,
        status: SendStatus,
    ): GearFormUiState {
        val hasForm = key.isNew || models is Choices.Loaded
        val canEdit = hasForm && status.allowsEdit()
        return GearFormUiState(
            kind = key.kind,
            isNew = key.isNew,
            form = form,
            models = models,
            calibratedAt = calibratedAt,
            hasForm = hasForm,
            canEdit = canEdit,
            canSave = canEdit && form.modelId != null,
            isSending = status == SendStatus.Sending,
            sendError = status.error(),
            isDone = status == SendStatus.Done,
        )
    }
}

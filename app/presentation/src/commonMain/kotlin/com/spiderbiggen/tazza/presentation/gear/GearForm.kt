package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.components.trimmedOrNull
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/**
 * What the user entered. It is saved as a whole, so it survives the system ending the app.
 * [hasMovedBurrs] is only for a grinder. [isStarted] is true once the values of existing gear are
 * filled in.
 */
@Serializable
internal data class GearForm(
    val modelId: String? = null,
    val nickname: String = "",
    val notes: String = "",
    val hasMovedBurrs: Boolean = false,
    val isStarted: Boolean = false,
)

/** Fills in the [stored] values, unless that was done before. */
internal fun GearForm.startedFrom(stored: OwnGear): GearForm =
    if (isStarted) this
    else
        GearForm(
            modelId = stored.modelId,
            nickname = stored.nickname.orEmpty(),
            notes = stored.notes.orEmpty(),
            isStarted = true,
        )

/** The gear to store under this [id], which is calibrated at [now] if the burrs were moved. */
internal fun GearForm.toGear(id: String, calibratedAt: Instant?, now: () -> Instant): OwnGear? =
    modelId?.let {
        OwnGear(
            id = id,
            modelId = it,
            nickname = nickname.trimmedOrNull(),
            notes = notes.trimmedOrNull(),
            calibratedAt = if (hasMovedBurrs) now() else calibratedAt,
        )
    }

/** The text fields of the gear form, starting with the texts of [form]. */
@Stable
internal class GearTexts(form: GearForm = GearForm()) {
    val nickname = TextFieldState(form.nickname)
    val notes = TextFieldState(form.notes)

    /** The [form] with the texts that are in the fields now. */
    fun copyInto(form: GearForm): GearForm =
        form.copy(nickname = nickname.text.toString(), notes = notes.text.toString())

    /** Puts the texts of [form] in the fields. */
    fun show(form: GearForm) {
        nickname.show(form.nickname)
        notes.show(form.notes)
    }
}

/**
 * What the gear form shows. For existing gear [models] has only its own model, and is loaded
 * together with its values. [calibratedAt] is since when the settings of a grinder count.
 */
internal data class GearFormUiState(
    val kind: GearKind,
    val isNew: Boolean = true,
    val form: GearForm = GearForm(),
    val models: Choices<GearModel> = Choices.Loading,
    val calibratedAt: Instant? = null,
    val isSending: Boolean = false,
    val sendError: ErrorMessage? = null,
    val isDone: Boolean = false,
) {
    /** False while the values of existing gear are not there, so there is nothing to correct. */
    val hasForm: Boolean
        get() = isNew || models is Choices.Loaded

    /** False from the moment the gear is sent, so what is stored is what the user sees. */
    val canEdit: Boolean
        get() = hasForm && !isSending && !isDone

    val canSave: Boolean
        get() = canEdit && form.modelId != null
}

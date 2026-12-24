package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.brews.parseNumber
import com.spiderbiggen.tazza.presentation.components.commaSeparated
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.photos.PhotoForm
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import kotlinx.serialization.Serializable

/** What the form for a shared row of the catalog is about. Beans have a form of their own. */
@Serializable
internal enum class CatalogKind {
    Roaster,
    Grinder,
    Brewer,
}

/** A text field of the form. Each kind has some of them. */
@Serializable
internal enum class CatalogField {
    Brand,
    Name,
    Aliases,
    Country,
    Website,
    Notes,
    MainMin,
    MainMax,
    MainStep,
    FineMin,
    FineMax,
    FineStep,
}

/**
 * What the user entered, as typed. It is saved as a whole, so it survives the system ending the
 * app. [burrTag] is not shown, but stored again as it was. [isStarted] is true once the values of
 * an existing row are filled in. Only a roaster has a [photo], its logo.
 */
@Serializable
internal data class CatalogForm(
    val texts: Map<CatalogField, String> = emptyMap(),
    val scale: GrinderScale = GrinderScale.Clicks,
    val finerIs: FinerIs = FinerIs.Lower,
    val category: MethodCategory? = null,
    val tempControl: TempControl? = null,
    val burrTag: String? = null,
    val isStarted: Boolean = false,
    val photo: PhotoForm = PhotoForm(),
) {
    operator fun get(field: CatalogField): String = texts[field].orEmpty().trim()

    /** The text of [field], or null when it is empty. */
    fun optional(field: CatalogField): String? = get(field).ifEmpty { null }

    /** The other names, which are separated by commas. */
    val aliases: List<String>
        get() = get(CatalogField.Aliases).commaSeparated()
}

/** The dial with these fields, or null when they are not a range with a step. */
internal fun CatalogForm.dial(
    min: CatalogField,
    max: CatalogField,
    step: CatalogField,
): DialRange? {
    val lowest = parseNumber(this[min])
    val highest = parseNumber(this[max])
    val change = parseNumber(this[step])
    val isRange = lowest != null && highest != null && change != null
    return if (isRange && lowest < highest && change > 0) DialRange(lowest, highest, change)
    else null
}

/** The text fields of the form, starting with the texts of [form]. */
@Stable
internal class CatalogTexts(form: CatalogForm = CatalogForm()) {
    private val fields =
        CatalogField.entries.associateWith { TextFieldState(form.texts[it].orEmpty()) }

    operator fun get(field: CatalogField): TextFieldState = fields.getValue(field)

    /** The [form] with the texts that are in the fields now. */
    fun copyInto(form: CatalogForm): CatalogForm =
        form.copy(
            texts = fields.mapValues { it.value.text.toString() }.filterValues { it.isNotEmpty() }
        )

    /** Puts the texts of [form] in the fields. */
    fun show(form: CatalogForm) = fields.forEach { (field, state) ->
        state.show(form.texts[field].orEmpty())
    }
}

/** What the form shows. [loadError] is why the values of an existing row are not there. */
internal data class CatalogFormUiState(
    val kind: CatalogKind,
    val isNew: Boolean = true,
    val form: CatalogForm = CatalogForm(),
    val loadError: ErrorMessage? = null,
    val isSending: Boolean = false,
    val sendError: ErrorMessage? = null,
    val isDone: Boolean = false,
    val photo: PhotoStatus = PhotoStatus.Idle,
) {
    /** False while the values of an existing row are not there. */
    val hasForm: Boolean
        get() = isNew || form.isStarted

    /** False from the moment the row is sent, so what is stored is what the user sees. */
    val canEdit: Boolean
        get() = hasForm && !isSending && !isDone

    val canSave: Boolean
        get() = canEdit && form.isComplete(kind) && photo != PhotoStatus.Uploading
}

package com.spiderbiggen.tazza.presentation.beans

import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** What there is to choose from in the bean form. */
internal data class BeanFormOptions(
    val roasters: Choices<Roaster> = Choices.Loading,
    val flavorTags: Choices<FlavorTag> = Choices.Loading,
    val origins: ImmutableList<Origin> = persistentListOf(),
)

/** Works out what the bean form shows. */
internal class MapBeanFormUiState {
    /** The [loadError] only counts while the values are not there. */
    operator fun invoke(
        key: BeanFormKey,
        form: BeanForm,
        options: BeanFormOptions,
        progress: FormProgress,
        loadError: ErrorMessage? = null,
    ): BeanFormUiState {
        val status = progress.status
        val hasForm = key.id == null || form.isStarted
        val canEdit = hasForm && status.allowsEdit()
        return BeanFormUiState(
            form = form,
            roasters = options.roasters,
            flavorTags = options.flavorTags,
            origins = options.origins,
            isNew = key.id == null,
            hasForm = hasForm,
            canEdit = canEdit,
            canSave = canEdit && form.canSave && progress.photo != PhotoStatus.Uploading,
            loadError = loadError.takeUnless { hasForm },
            isSending = status == SendStatus.Sending,
            sendError = status.error(),
            savedBean = form.ids?.bean?.takeIf { status == SendStatus.Done },
            isDeleted = status == SendStatus.Deleted,
            photo = progress.photo,
            isUnknownBarcode = key.barcode != null,
        )
    }
}

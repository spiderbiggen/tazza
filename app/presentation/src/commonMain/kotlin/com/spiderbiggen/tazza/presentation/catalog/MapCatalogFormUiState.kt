package com.spiderbiggen.tazza.presentation.catalog

import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoStatus

/** Works out what the form for a shared row shows. */
internal class MapCatalogFormUiState {
    operator fun invoke(
        key: CatalogFormKey,
        form: CatalogForm,
        progress: FormProgress,
    ): CatalogFormUiState {
        val status = progress.status
        val hasForm = key.isNew || form.isStarted
        val canEdit = hasForm && status.allowsEdit()
        val isUploading = progress.photo == PhotoStatus.Uploading
        return CatalogFormUiState(
            kind = key.kind,
            isNew = key.isNew,
            form = form,
            hasForm = hasForm,
            canEdit = canEdit,
            canSave = canEdit && form.isComplete(key.kind) && !isUploading,
            loadError = progress.loadError,
            isSending = status == SendStatus.Sending,
            sendError = status.error(),
            isDone = status == SendStatus.Done,
            photo = progress.photo,
        )
    }
}

package com.spiderbiggen.tazza.presentation.recipes

import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus

/** Works out what the form for an own method shows. */
internal class MapMethodFormUiState {
    /** The [loadError] only counts while the values are not there. */
    operator fun invoke(
        isNew: Boolean,
        form: MethodForm,
        loadError: ErrorMessage?,
        status: SendStatus,
    ): MethodFormUiState {
        val isLoaded = isNew || form.isStarted
        return MethodFormUiState(
            isNew = isNew,
            isLoaded = isLoaded,
            loadError = loadError.takeUnless { isLoaded },
            category = form.category,
            status = status,
            canEdit = isLoaded && status.allowsEdit(),
        )
    }
}

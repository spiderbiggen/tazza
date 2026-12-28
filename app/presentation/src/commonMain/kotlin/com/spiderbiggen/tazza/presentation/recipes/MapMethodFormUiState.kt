package com.spiderbiggen.tazza.presentation.recipes

import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus

/** Works out what the form for an own method shows. */
internal class MapMethodFormUiState {
    operator fun invoke(
        isNew: Boolean,
        isLoaded: Boolean,
        loadError: ErrorMessage?,
        category: MethodCategory?,
        status: SendStatus,
    ): MethodFormUiState =
        MethodFormUiState(
            isNew = isNew,
            isLoaded = isLoaded,
            loadError = loadError,
            category = category,
            status = status,
            canEdit = isLoaded && status.allowsEdit(),
        )
}

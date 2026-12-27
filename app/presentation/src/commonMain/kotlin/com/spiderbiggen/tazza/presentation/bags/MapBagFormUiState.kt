package com.spiderbiggen.tazza.presentation.bags

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.datetime.LocalDate

/** The [bean] of a bag, and the bag that is [stored] when it is corrected. */
internal data class LoadedBag(val bean: BeanDetail, val stored: Bag?)

/** Works out what the bag form shows. */
internal class MapBagFormUiState {
    /** What is [loaded] is null while it is loading. A bag that is not [isNew] is corrected. */
    operator fun invoke(
        isNew: Boolean,
        loaded: Either<DomainError, LoadedBag>?,
        form: BagForm,
        today: LocalDate,
        status: SendStatus,
    ): BagFormUiState =
        loaded?.fold(
            {
                val missing = if (isNew) ErrorMessage.BeanNotFound else ErrorMessage.BagNotFound
                BagFormUiState.Error(it.toPersonalErrorMessage(missing))
            },
            { (bean, stored) ->
                BagFormUiState.Content(
                    bean = bean,
                    stored = stored,
                    today = today,
                    form = form,
                    canEdit = status.allowsEdit(),
                    canSave = status.allowsEdit() && form.canSave,
                    isSaving = status == SendStatus.Sending,
                    saveError = status.error(),
                    isDone = status == SendStatus.Done || status == SendStatus.Deleted,
                    isDeleted = status == SendStatus.Deleted,
                )
            },
        ) ?: BagFormUiState.Loading
}

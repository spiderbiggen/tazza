package com.spiderbiggen.tazza.presentation.login

import com.spiderbiggen.tazza.presentation.SendStatus

/** Works out what the login screen shows. */
internal class MapLoginUiState {
    operator fun invoke(isFilledIn: Boolean, status: SendStatus): LoginUiState =
        LoginUiState(
            canSubmit = isFilledIn && status.allowsEdit(),
            isSubmitting = status == SendStatus.Sending,
            error = status.error(),
            isLoggedIn = status == SendStatus.Done,
        )
}

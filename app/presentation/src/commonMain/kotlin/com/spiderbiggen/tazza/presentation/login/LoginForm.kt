package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable

/**
 * The part of the login that a password manager works with. It differs per platform: a browser only
 * knows the fields of an HTML form.
 */
internal interface LoginForm {
    /** The fields for the username and the password. */
    @Composable fun Fields()

    /** For the button. A browser offers to keep a password once its form is submitted. */
    fun submit()
}

/**
 * The form for the [username] and [password]. [onSubmit] runs when the user confirms with the
 * keyboard, and after [LoginForm.submit].
 */
@Composable
internal expect fun rememberLoginForm(
    username: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
): LoginForm

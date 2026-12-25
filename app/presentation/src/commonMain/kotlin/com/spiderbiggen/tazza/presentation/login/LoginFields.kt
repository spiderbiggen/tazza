package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable

/**
 * The fields for the [username] and [password], which a password manager can fill in. That is why
 * they differ per platform: a browser only knows the fields of an HTML form. [onSubmit] runs when
 * the user confirms with the keyboard.
 */
@Composable
internal expect fun LoginFields(
    username: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
)

package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaTextField
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.SubmitButton
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.go_back
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.login_title
import com.spiderbiggen.tazza.presentation.resources.password
import com.spiderbiggen.tazza.presentation.resources.username
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The login screen, connected to its view model. [onLoggedIn] runs once the login succeeded. */
@Composable
internal fun LoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
    viewModel: LoginViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    LaunchedEffect(state.isLoggedIn) { if (state.isLoggedIn) currentOnLoggedIn() }
    LoginScreen(
        state = state,
        onUsernameChange = viewModel::setUsername,
        onPasswordChange = viewModel::setPassword,
        onSubmit = viewModel::submit,
        onBack = onBack,
    )
}

/** The login screen in the given [state]. */
// The mask belongs to the text field overload that takes hoisted strings, see TazzaTextField.
@Suppress("DEPRECATION")
@Composable
internal fun LoginScreen(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.login_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = { TazzaBackButton(onBack, stringResource(Res.string.go_back)) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        ) {
            TazzaTextField(
                value = state.username,
                onValueChange = onUsernameChange,
                label = stringResource(Res.string.username),
                keyboardOptions =
                    KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
            )
            TazzaTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = stringResource(Res.string.password),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            )
            state.error?.let { ErrorText(it) }
            SubmitButton(
                label = stringResource(Res.string.log_in),
                onClick = onSubmit,
                enabled = state.canSubmit,
                inProgress = state.isSubmitting,
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LoginPreview() {
    TazzaTheme { LoginScreen(LoginUiState("barista", "secret"), {}, {}, {}, {}) }
}

@PreviewLightDark
@Composable
private fun LoginWrongPasswordPreview() {
    val state = LoginUiState("barista", error = ErrorMessage.WrongCredentials)
    TazzaTheme { LoginScreen(state, {}, {}, {}, {}) }
}

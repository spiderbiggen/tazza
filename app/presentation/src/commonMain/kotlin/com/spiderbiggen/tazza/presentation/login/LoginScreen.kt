package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaBackButton
import com.spiderbiggen.tazza.design.components.TazzaPasswordField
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

/**
 * The login screen, connected to its view model. [onLoggedIn] runs once the login succeeded, and
 * [onBack] is null when there is nothing to go back to.
 */
@Composable
internal fun LoginScreen(
    onBack: (() -> Unit)?,
    onLoggedIn: () -> Unit,
    viewModel: LoginViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)
    LaunchedEffect(state.isLoggedIn) { if (state.isLoggedIn) currentOnLoggedIn() }
    LoginScreen(
        state = state,
        username = viewModel.username,
        password = viewModel.password,
        onSubmit = viewModel::submit,
        onBack = onBack,
    )
}

/** The login screen in the given [state], with [username] and [password] in its text fields. */
@Composable
internal fun LoginScreen(
    state: LoginUiState,
    username: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            Text(stringResource(Res.string.login_title), Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = {
            onBack?.let { TazzaBackButton(it, stringResource(Res.string.go_back)) }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(TazzaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.lg),
        ) {
            TazzaTextField(
                state = username,
                label = stringResource(Res.string.username),
                modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.Username },
                keyboardOptions =
                    KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
            )
            TazzaPasswordField(
                state = password,
                label = stringResource(Res.string.password),
                onDone = onSubmit,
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
    TazzaTheme {
        LoginScreen(
            LoginUiState(isFilledIn = true),
            TextFieldState("barista"),
            TextFieldState("secret"),
            {},
            {},
        )
    }
}

@PreviewLightDark
@Composable
private fun LoginWrongPasswordPreview() {
    val state = LoginUiState(error = ErrorMessage.WrongCredentials)
    TazzaTheme { LoginScreen(state, TextFieldState("barista"), TextFieldState(), {}, {}) }
}

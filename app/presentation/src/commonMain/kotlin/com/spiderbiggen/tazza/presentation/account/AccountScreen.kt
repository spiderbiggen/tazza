package com.spiderbiggen.tazza.presentation.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.TazzaCard
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.FormColumn
import com.spiderbiggen.tazza.presentation.components.LoginButton
import com.spiderbiggen.tazza.presentation.components.MessageState
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.components.RowTitle
import com.spiderbiggen.tazza.presentation.components.ScreenTitle
import com.spiderbiggen.tazza.presentation.components.TazzaScreen
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.account_export
import com.spiderbiggen.tazza.presentation.resources.account_export_brews
import com.spiderbiggen.tazza.presentation.resources.account_export_brews_hint
import com.spiderbiggen.tazza.presentation.resources.account_export_everything
import com.spiderbiggen.tazza.presentation.resources.account_export_everything_hint
import com.spiderbiggen.tazza.presentation.resources.account_export_hint
import com.spiderbiggen.tazza.presentation.resources.account_export_photos
import com.spiderbiggen.tazza.presentation.resources.account_export_photos_hint
import com.spiderbiggen.tazza.presentation.resources.account_exporting
import com.spiderbiggen.tazza.presentation.resources.account_logged_in_as
import com.spiderbiggen.tazza.presentation.resources.account_not_logged_out
import com.spiderbiggen.tazza.presentation.resources.account_only_here
import com.spiderbiggen.tazza.presentation.resources.account_saved
import com.spiderbiggen.tazza.presentation.resources.account_title
import com.spiderbiggen.tazza.presentation.resources.account_unsent
import com.spiderbiggen.tazza.presentation.resources.cancel
import com.spiderbiggen.tazza.presentation.resources.log_out
import com.spiderbiggen.tazza.presentation.resources.log_out_hint
import com.spiderbiggen.tazza.presentation.resources.log_out_question
import com.spiderbiggen.tazza.presentation.resources.offline_ok
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the Account screen can ask for. */
internal class AccountActions(
    val onBack: () -> Unit = {},
    val onExport: (ExportKind) -> Unit = {},
    val onLogin: () -> Unit = {},
    val onLogout: () -> Unit = {},
    /** The user has seen that they are logged out. */
    val onLoggedOut: () -> Unit = {},
)

/** The login of the user, connected to its [viewModel]. */
@Composable
internal fun AccountScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLoggedOut by rememberUpdatedState(onLoggedOut)
    LaunchedEffect(state.logout) { if (state.logout == Logout.Done) currentOnLoggedOut() }
    val saver = rememberFileSaver(viewModel::export)
    AccountScreen(
        state,
        AccountActions(
            onBack = onBack,
            onExport = { saver(it, viewModel.fileName(it)) },
            onLogin = onLogin,
            onLogout = viewModel::logout,
            onLoggedOut = onLoggedOut,
        ),
    )
}

/** The login of the user, taking their data along and logging out, in the given [state]. */
@Composable
internal fun AccountScreen(
    state: AccountUiState,
    actions: AccountActions,
    modifier: Modifier = Modifier,
) {
    TazzaScreen(
        title = {
            ScreenTitle(Res.string.account_title)
        },
        modifier = modifier,
        onBack = actions.onBack,
    ) { padding ->
        if (state.logout == Logout.OnlyHere) {
            MessageState(stringResource(Res.string.account_only_here), Modifier.padding(padding)) {
                Button(actions.onLoggedOut) { Text(stringResource(Res.string.offline_ok)) }
            }
        } else {
            FormColumn(padding) {
                state.username?.let {
                    Text(stringResource(Res.string.account_logged_in_as, it))
                }
                Exports(state, actions)
                LogoutButton(state, actions.onLogout)
                if (state.logout == Logout.Failed) {
                    Text(
                        stringResource(Res.string.account_not_logged_out),
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun Exports(state: AccountUiState, actions: AccountActions) {
    Text(
        stringResource(Res.string.account_export),
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    Muted(stringResource(Res.string.account_export_hint))
    ExportKind.entries.forEach { kind ->
        TazzaCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth()
                    .clickable(enabled = state.isIdle, role = Role.Button) {
                        actions.onExport(kind)
                    }
                    .padding(TazzaTheme.spacing.lg)
            ) {
                RowTitle(stringResource(kind.title))
                Muted(stringResource(kind.hint))
            }
        }
    }
    state.exporting?.let {
        val description = stringResource(Res.string.account_exporting)
        LinearProgressIndicator(
            Modifier.fillMaxWidth().semantics { contentDescription = description }
        )
    }
    state.saved?.let {
        Text(
            stringResource(Res.string.account_saved, stringResource(it.title)),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    state.exportError?.let { error ->
        ErrorText(error)
        LoginButton(error, actions.onLogin)
    }
}

private val ExportKind.title: StringResource
    get() =
        when (this) {
            ExportKind.Everything -> Res.string.account_export_everything
            ExportKind.Brews -> Res.string.account_export_brews
            ExportKind.Photos -> Res.string.account_export_photos
        }

private val ExportKind.hint: StringResource
    get() =
        when (this) {
            ExportKind.Everything -> Res.string.account_export_everything_hint
            ExportKind.Brews -> Res.string.account_export_brews_hint
            ExportKind.Photos -> Res.string.account_export_photos_hint
        }

/** Logs out after the user confirms it. */
@Composable
private fun LogoutButton(state: AccountUiState, onLogout: () -> Unit) {
    var asks by rememberSaveable { mutableStateOf(false) }
    if (asks) {
        AlertDialog(
            onDismissRequest = { asks = false },
            title = { Text(stringResource(Res.string.log_out_question)) },
            text = { Text(consequence(state.unsent)) },
            confirmButton = {
                TextButton({
                    asks = false
                    onLogout()
                }) {
                    Text(stringResource(Res.string.log_out))
                }
            },
            dismissButton = {
                TextButton({ asks = false }) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
    OutlinedButton({ asks = true }, Modifier.fillMaxWidth(), enabled = state.isIdle) {
        Text(stringResource(Res.string.log_out))
    }
}

@Composable
private fun consequence(unsent: Int): String =
    if (unsent == 0) stringResource(Res.string.log_out_hint)
    else pluralStringResource(Res.plurals.account_unsent, unsent, unsent)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AccountPreview() {
    TazzaTheme {
        AccountScreen(AccountUiState("barista", saved = ExportKind.Brews), AccountActions())
    }
}

@PreviewLightDark
@Composable
private fun AccountErrorPreview() {
    val state = AccountUiState("barista", exportError = ErrorMessage.LoginExpired)
    TazzaTheme { AccountScreen(state, AccountActions()) }
}

@PreviewLightDark
@Composable
private fun AccountOnlyHerePreview() {
    TazzaTheme { AccountScreen(AccountUiState(logout = Logout.OnlyHere), AccountActions()) }
}

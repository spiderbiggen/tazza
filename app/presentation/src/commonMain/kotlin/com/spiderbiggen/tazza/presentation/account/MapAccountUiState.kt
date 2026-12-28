package com.spiderbiggen.tazza.presentation.account

import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.presentation.ErrorMessage

/** How far an export is. */
internal sealed interface ExportStatus {
    data object Idle : ExportStatus

    data class Running(val kind: ExportKind) : ExportStatus

    data class Saved(val kind: ExportKind) : ExportStatus

    data class Failed(val message: ErrorMessage) : ExportStatus

    /** What is left of it after a login, which solves [ErrorMessage.LoginExpired]. */
    fun afterLogin(): ExportStatus = if (this == Failed(ErrorMessage.LoginExpired)) Idle else this
}

/** Works out what the account screen shows. */
internal class MapAccountUiState {
    operator fun invoke(
        username: String?,
        unsent: Int,
        export: ExportStatus,
        logout: Logout?,
    ): AccountUiState =
        AccountUiState(
            username = username,
            unsent = unsent,
            exporting = (export as? ExportStatus.Running)?.kind,
            saved = (export as? ExportStatus.Saved)?.kind,
            exportError = (export as? ExportStatus.Failed)?.message,
            logout = logout,
            isIdle = export !is ExportStatus.Running && (logout == null || logout == Logout.Failed),
        )
}

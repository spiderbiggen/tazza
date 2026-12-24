package com.spiderbiggen.tazza.presentation.account

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.domain.repositories.ExportKind

/** A file that the user chose to save something in. */
internal interface SavedFile {
    /** Adds [part] to the file. It throws when that is not possible. */
    suspend fun write(part: ByteArray)

    /** Ends the file, or removes what was written when it [isComplete] is false. */
    suspend fun close(isComplete: Boolean)
}

/** Lets the user choose where to save a file of this kind, with the name to suggest. */
internal typealias FileSaver = (kind: ExportKind, name: String) -> Unit

/** The [FileSaver] of the platform. [onChosen] gets the file, unless the user cancels. */
@Composable
internal expect fun rememberFileSaver(onChosen: (ExportKind, SavedFile) -> Unit): FileSaver

internal val ExportKind.extension: String
    get() =
        when (this) {
            ExportKind.Everything -> "json"
            ExportKind.Brews -> "csv"
            ExportKind.Photos -> "zip"
        }

internal val ExportKind.mimeType: String
    get() =
        when (this) {
            ExportKind.Everything -> "application/json"
            ExportKind.Brews -> "text/csv"
            ExportKind.Photos -> "application/zip"
        }

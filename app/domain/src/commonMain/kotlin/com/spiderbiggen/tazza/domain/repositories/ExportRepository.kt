package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError

/** What the user can take along. */
enum class ExportKind {
    /** All their data, as JSON. */
    Everything,
    /** Their brew log, as CSV. */
    Brews,
    /** The photos of their data, as a zip. */
    Photos,
}

/** Copies of what the user has, to keep outside the app. */
interface ExportRepository {
    /**
     * Passes the file on to [write] in parts, in order. After an error the parts are not the whole
     * file. What [write] throws counts as [DomainError.Unavailable].
     */
    suspend fun export(
        kind: ExportKind,
        write: suspend (ByteArray) -> Unit,
    ): Either<DomainError, Unit>
}

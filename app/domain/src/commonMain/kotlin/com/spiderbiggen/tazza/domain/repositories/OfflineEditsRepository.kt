package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The edits that the user made while the server could not be reached. */
interface OfflineEditsRepository {
    val edits: StateFlow<OfflineEdits>

    /** Sends those that wait. Gives [DomainError.Unavailable] when some still do. */
    suspend fun send(): Either<DomainError, Unit>

    /** The user has seen how many were refused. */
    suspend fun forgetRefused()
}

/** For an app that needs the server for every edit. */
object NoOfflineEdits : OfflineEditsRepository {
    override val edits: StateFlow<OfflineEdits> = MutableStateFlow(OfflineEdits())

    override suspend fun send(): Either<DomainError, Unit> = Unit.right()

    override suspend fun forgetRefused() = Unit
}

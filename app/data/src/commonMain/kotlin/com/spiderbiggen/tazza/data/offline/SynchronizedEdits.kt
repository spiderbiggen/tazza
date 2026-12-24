package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import kotlinx.coroutines.flow.StateFlow

/** The edits that the [synchronizer] has to send. */
internal class SynchronizedEdits(private val synchronizer: Synchronizer) : OfflineEditsRepository {
    override val edits: StateFlow<OfflineEdits> = synchronizer.offlineEdits

    override suspend fun send(): Either<DomainError, Unit> = synchronizer.sendWaiting()

    override suspend fun forgetRefused() = synchronizer.forgetRefused()
}

/** How many edits wait and how many were refused. */
internal suspend fun LocalTransaction.offlineEdits() =
    OfflineEdits(waiting = edits().size, refused = refused())

internal suspend fun LocalTransaction.countRefused() =
    set(StoredValue.REFUSED, (refused() + 1).toString())

private suspend fun LocalTransaction.refused(): Int = get(StoredValue.REFUSED)?.toIntOrNull() ?: 0

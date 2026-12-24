package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Adds to [online] that the device knows its user without the server, and forgets them at logout.
 */
internal class OfflineAuthRepository(
    private val online: AuthRepository,
    private val synchronizer: Synchronizer,
    private val owner: StoreOwner,
) : AuthRepository by online {
    override suspend fun getUser(): Either<DomainError, User> =
        online
            .getUser()
            .fold(
                ifLeft = { error ->
                    val known = if (error is DomainError.Unavailable) owner.knownUser() else null
                    known?.let { User(UserId(it.id), it.username, it.isAdmin) }?.right()
                        ?: error.left()
                },
                ifRight = { it.right() },
            )

    override suspend fun logout(): Either<DomainError, Unit> {
        synchronizer.sendWaiting()
        return try {
            online.logout()
        } finally {
            withContext(NonCancellable) { synchronizer.clear() }
        }
    }
}

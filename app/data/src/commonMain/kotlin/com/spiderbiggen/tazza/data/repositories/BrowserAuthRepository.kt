package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.model.CreateToken
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.data.rows.CatalogMemory
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Logs a browser in with a cookie that the server sets, and that no script can read. So only the
 * server knows whether there is a login, and only it can end one.
 */
internal class BrowserAuthRepository(
    private val api: AuthApi,
    private val catalog: CatalogMemory,
) : AuthRepository {
    private val mutableLogins = MutableSharedFlow<Unit>()
    override val logins: SharedFlow<Unit> = mutableLogins.asSharedFlow()

    /** True until the server says otherwise, because a page that was just loaded cannot tell. */
    @Volatile private var mayBeLoggedIn = true

    override suspend fun isLoggedIn(): Boolean = mayBeLoggedIn

    override suspend fun getUser(): Either<DomainError, User> =
        apiCall(api::getMe) { User(UserId(it.id), it.username, it.isAdmin) }
            .onRight { mayBeLoggedIn = true }
            .onLeft { if (it == DomainError.Unauthorized) mayBeLoggedIn = false }

    override suspend fun login(
        username: String,
        password: String,
        deviceName: String,
    ): Either<DomainError, Unit> =
        apiCall({ api.createSession(CreateToken(deviceName, password, username)) }) {}
            .onRight {
                mayBeLoggedIn = true
                // After an expired login this can be another user.
                catalog.clear()
                mutableLogins.emit(Unit)
            }

    override suspend fun logout(): Either<DomainError, Unit> =
        apiCall({ api.deleteSession() }) {}
            .onRight {
                mayBeLoggedIn = false
                catalog.clear()
            }
}

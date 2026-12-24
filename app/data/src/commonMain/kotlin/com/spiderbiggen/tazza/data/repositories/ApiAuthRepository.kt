package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.recover
import arrow.core.right
import com.spiderbiggen.tazza.data.api.client.AuthApi
import com.spiderbiggen.tazza.data.api.model.CreateToken
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.TokenId
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext

internal class ApiAuthRepository(private val api: AuthApi, private val tokenStore: TokenStore) :
    AuthRepository {
    private val mutableLogins = MutableSharedFlow<Unit>()
    override val logins: SharedFlow<Unit> = mutableLogins.asSharedFlow()

    override suspend fun isLoggedIn(): Boolean = tokenStore.get() != null

    override suspend fun getUser(): Either<DomainError, User> =
        apiCall(api::getMe) { User(UserId(it.id), it.username, it.isAdmin) }

    override suspend fun login(
        username: String,
        password: String,
        deviceName: String,
    ): Either<DomainError, Unit> = either {
        val issued =
            apiCall(
                    call = { api.createToken(CreateToken(deviceName, password, username)) },
                    redactDecodeErrors = true,
                ) {
                    AuthToken(TokenId(it.id), it.token)
                }
                .bind()
        saveToken(issued).bind()
        mutableLogins.emit(Unit)
    }

    override suspend fun logout(): Either<DomainError, Unit> {
        val token = tokenStore.get() ?: return Unit.right()
        val revoked =
            try {
                apiCall({ api.revokeToken(token.id.value) }) {}
                    .recover { error ->
                        // The server no longer knows this token, which is what we wanted.
                        if (error == DomainError.Unauthorized || error == DomainError.NotFound) Unit
                        else raise(error)
                    }
            } finally {
                withContext(NonCancellable) { tokenStore.clear() }
            }
        return revoked
    }

    private suspend fun saveToken(token: AuthToken): Either<DomainError, Unit> =
        try {
            tokenStore.save(token).right()
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            DomainError.Unexpected(e).left()
        }
}

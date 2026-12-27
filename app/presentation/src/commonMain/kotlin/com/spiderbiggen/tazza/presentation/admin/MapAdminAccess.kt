package com.spiderbiggen.tazza.presentation.admin

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.presentation.toErrorMessage

/** Works out whether the admin view can be used. */
internal class MapAdminAccess {
    /** A [user] that is null is being looked up. [attempt] is the number of the next login. */
    operator fun invoke(user: Either<DomainError, User>?, attempt: Int): AdminAccess =
        user?.fold(
            {
                if (it == DomainError.Unauthorized) AdminAccess.LoggedOut(attempt)
                else AdminAccess.Failed(it.toErrorMessage())
            },
            { if (it.isAdmin) AdminAccess.Granted else AdminAccess.NotAdmin(it.name) },
        ) ?: AdminAccess.Checking
}

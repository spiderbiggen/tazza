package com.spiderbiggen.tazza.presentation.admin

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class MapAdminAccessTest {
    private val map = MapAdminAccess()

    @Test
    fun `given each answer when mapped then only an admin gets in`() {
        assertEquals(AdminAccess.Checking, map(null, 0))
        assertEquals(AdminAccess.LoggedOut(2), map(DomainError.Unauthorized.left(), 2))
        assertEquals(
            AdminAccess.Failed(ErrorMessage.Unavailable),
            map(DomainError.Unavailable().left(), 0),
        )
        val user = User(UserId("id"), "anna")
        assertEquals(AdminAccess.NotAdmin("anna"), map(user.right(), 0))
        assertEquals(AdminAccess.Granted, map(user.copy(isAdmin = true).right(), 0))
    }
}

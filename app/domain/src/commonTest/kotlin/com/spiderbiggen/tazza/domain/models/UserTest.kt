package com.spiderbiggen.tazza.domain.models

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserTest {
    private val user = User(UserId("me"), "barista")

    @Test
    fun `given each creator when asked then only the own rows may be changed`() {
        assertTrue(user.mayChange(UserId("me")))
        assertFalse(user.mayChange(UserId("other")))
        assertFalse(user.mayChange(null))
    }

    @Test
    fun `given an admin when asked then every row may be changed`() {
        val admin = user.copy(isAdmin = true)

        assertTrue(admin.mayChange(UserId("other")))
        assertTrue(admin.mayChange(null))
    }
}

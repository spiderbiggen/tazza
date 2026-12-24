package com.spiderbiggen.tazza.domain.models

/** The user this device is logged in as. */
data class User(val id: UserId, val name: String, val isAdmin: Boolean = false) {
    /**
     * True when the user may change a row of the shared catalog that was added by [creator], which
     * is null for a built-in one. The server still refuses it when others use the row.
     */
    fun mayChange(creator: UserId?): Boolean = isAdmin || creator == id
}

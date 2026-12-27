package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.presentation.components.SaveStatus

/** How far storing or deleting something is. */
internal sealed interface SendStatus {
    data object Idle : SendStatus

    data object Sending : SendStatus

    /** It is stored, or done in another way than [Deleted]. */
    data object Done : SendStatus

    data object Deleted : SendStatus

    data class Failed(val message: ErrorMessage) : SendStatus

    /** What is left of it after a login, which solves [ErrorMessage.LoginExpired]. */
    fun afterLogin(): SendStatus = if (this == Failed(ErrorMessage.LoginExpired)) Idle else this

    /** False from the moment something is sent, so what is stored is what the user sees. */
    fun allowsEdit(): Boolean = this == Idle || this is Failed

    /** Why it failed, or null. */
    fun error(): ErrorMessage? = (this as? Failed)?.message

    /** The same for the save button of a form that [canSave] or not. */
    fun toSaveStatus(canSave: Boolean) = SaveStatus(canSave, this == Sending, error())
}

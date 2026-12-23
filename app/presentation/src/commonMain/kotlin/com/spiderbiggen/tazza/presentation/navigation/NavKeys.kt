package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

/** The list of all beans, where the app starts. */
@Serializable internal data object BeanListKey : NavKey

/** The detail screen of the bean with this [id]. */
@Serializable internal data class BeanDetailKey(val id: String) : NavKey

/** The form to log an espresso with the bean with this [beanId]. */
@Serializable internal data class LogBrewKey(val beanId: String) : NavKey

/** The form to add a bean. */
@Serializable internal data object AddBeanKey : NavKey

/** The form to add a grinder, which is stored under this [id]. */
@Serializable internal data class AddGrinderKey(val id: String) : NavKey

/**
 * The login screen. After a login it makes place for [continueTo], or for the screen below it when
 * that is null.
 */
@Serializable internal data class LoginKey(val continueTo: NavKey? = null) : NavKey

/**
 * How the back stack is saved. Every key must be registered here: Wasm has no reflection to find
 * its serializer.
 */
internal val navConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(BeanListKey::class)
            subclass(BeanDetailKey::class)
            subclass(LogBrewKey::class)
            subclass(AddBeanKey::class)
            subclass(AddGrinderKey::class)
            subclass(LoginKey::class)
        }
    }
}

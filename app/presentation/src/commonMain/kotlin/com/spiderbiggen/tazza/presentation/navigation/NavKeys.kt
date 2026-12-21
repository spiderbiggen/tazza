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

/**
 * How the back stack is saved. Every key must be registered here: Wasm has no reflection to find
 * its serializer.
 */
internal val navConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(BeanListKey::class)
            subclass(BeanDetailKey::class)
        }
    }
}

package com.spiderbiggen.tazza.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.json.Json

/** Keeps [value] for when the system ends the app. */
internal inline fun <reified T> SavedStateHandle.store(key: String, value: T) {
    this[key] = Json.encodeToString(value)
}

/** What [store] kept, or null when that is nothing. */
internal inline fun <reified T : Any> SavedStateHandle.load(key: String): T? =
    get<String>(key)?.let { Json.decodeFromString<T>(it) }

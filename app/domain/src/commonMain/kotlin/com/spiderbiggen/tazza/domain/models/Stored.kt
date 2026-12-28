package com.spiderbiggen.tazza.domain.models

/**
 * What the app has of something without asking the server. It [isComplete] once all of it was
 * loaded; until then the [value] may lack a part, or everything.
 */
data class Stored<out T>(val value: T, val isComplete: Boolean) {
    fun <R> map(transform: (T) -> R): Stored<R> = Stored(transform(value), isComplete)
}

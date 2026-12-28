package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** What [load] gave last, which is [empty] at first. It is gone when the app closes. */
internal class Remembered<T>(
    private val empty: T,
    private val load: suspend () -> Either<DomainError, T>,
) {
    private data class State<T>(val stored: Stored<T>, val started: Int, val shown: Int)

    private val state = MutableStateFlow(State(Stored(empty, isComplete = false), 0, 0))

    val stored: Flow<Stored<T>> = state.map { it.stored }

    /** Loads it again. An answer to an older request never replaces that to a newer one. */
    suspend fun refresh(): Either<DomainError, Unit> {
        var number = 0
        state.update { old -> old.copy(started = old.started + 1).also { number = it.started } }
        return load().map { value ->
            state.update { old ->
                if (number <= old.shown) old
                else old.copy(stored = Stored(value, isComplete = true), shown = number)
            }
        }
    }

    /** Changes what is remembered, without a request. */
    fun update(change: (T) -> T) = state.update { it.copy(stored = it.stored.map(change)) }

    /** Forgets it, and ignores the answers to requests that are still on their way. */
    fun clear() = state.update {
        it.copy(stored = Stored(empty, isComplete = false), shown = it.started)
    }
}

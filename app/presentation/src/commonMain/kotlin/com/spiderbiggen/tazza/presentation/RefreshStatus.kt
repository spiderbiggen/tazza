package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** How far asking the server for newer data is, with why parts of it did not come. */
internal sealed interface RefreshStatus {
    /** It is on its way. [failures] are those of the time before. */
    data class Running(val failures: Map<DataPart, DomainError> = emptyMap()) : RefreshStatus

    data class Finished(val failures: Map<DataPart, DomainError> = emptyMap()) : RefreshStatus

    /** The same, unless something is sent: what the form shows then stays until that is done. */
    fun during(status: SendStatus): RefreshStatus = if (status.allowsEdit()) this else Finished()
}

/** Asks the server for newer data with [request], which gives why parts of it did not come. */
internal class Refresh(
    private val scope: CoroutineScope,
    private val request: suspend () -> Map<DataPart, DomainError>,
) {
    private val mutableStatus = MutableStateFlow<RefreshStatus>(RefreshStatus.Running())
    val status: StateFlow<RefreshStatus> = mutableStatus.asStateFlow()

    private var running: Job? = null

    /** Asks for it, unless that is still going on. */
    fun start() {
        if (running?.isActive != true) restart()
    }

    /** Asks for it again, for when the user logged in since. */
    fun restart() {
        running?.cancel()
        val failures = (status.value as? RefreshStatus.Finished)?.failures.orEmpty()
        mutableStatus.value = RefreshStatus.Running(failures)
        running = scope.launch { mutableStatus.value = RefreshStatus.Finished(request()) }
    }
}

/** Refreshes the bean with this [id] and these [parts]. */
internal suspend fun Refresher.refreshWithBean(
    id: BeanId,
    parts: Set<DataPart>,
): Map<DataPart, DomainError> = coroutineScope {
    val others = async { refresh(parts) }
    val failure = refreshBean(id).leftOrNull()
    others.await() + listOfNotNull(failure).associateBy { DataPart.Beans }
}

/**
 * What to show of this data, which is null while the device is still being read: the data itself,
 * an error in its place, or null for a loading indicator.
 *
 * A value of null means that there is nothing to show, for example because a row is gone. When the
 * data is not complete and the rest did not come, an error is shown, or with [showsPart] what there
 * is.
 */
internal fun <T : Any> Stored<T?>?.toShow(
    refresh: RefreshStatus,
    showsPart: Boolean = false,
): Either<DomainError, T>? {
    val isComplete = this?.isComplete == true
    val part = this?.value.takeIf { isComplete || showsPart }
    return when (refresh) {
        is RefreshStatus.Running ->
            // A part that was already shown stays.
            part?.takeIf { isComplete || refresh.failures.isNotEmpty() }?.right()
        is RefreshStatus.Finished -> {
            val failure = refresh.failures.minByOrNull { it.key }?.value
            when {
                refresh.isLoginRejected -> DomainError.Unauthorized.left()
                part != null && (isComplete || failure != null) -> part.right()
                failure != null -> failure.left()
                isComplete -> DomainError.NotFound.left()
                // What the server gave may still be on its way through the store.
                else -> null
            }
        }
    }
}

/** Whether the server did not give the user's own rows because it rejects the login. */
internal val RefreshStatus.isLoginRejected: Boolean
    get() =
        this is RefreshStatus.Finished &&
            failures.any { (part, error) ->
                part.isPersonal && error == DomainError.Unauthorized
            }

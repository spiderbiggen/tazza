package com.spiderbiggen.tazza.domain.repositories

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Tells when this app changed the shared catalog. The repositories share one. */
class CatalogChanges {
    private val mutableChanges = MutableSharedFlow<Unit>()

    /** Emits after each row of the catalog that was stored or deleted. */
    val changes: SharedFlow<Unit> = mutableChanges.asSharedFlow()

    suspend fun announce() = mutableChanges.emit(Unit)
}

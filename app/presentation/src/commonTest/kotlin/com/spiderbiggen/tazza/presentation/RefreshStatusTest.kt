package com.spiderbiggen.tazza.presentation

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.presentation.RefreshStatus.Finished
import com.spiderbiggen.tazza.presentation.RefreshStatus.Running
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class RefreshStatusTest {
    private val gone = DomainError.Unavailable()
    private val failed = Finished(mapOf(DataPart.Beans to gone))
    private val rejected =
        Finished(mapOf(DataPart.Beans to gone, DataPart.Bags to DomainError.Unauthorized))
    private val all = Stored("all", isComplete = true)
    private val part = Stored("part", isComplete = false)
    private val nothing = Stored<String?>(null, isComplete = true)

    @Test
    fun `given all data when refreshed or not then it is shown`() {
        listOf(Running(), Running(failed.failures), Finished(), failed).forEach {
            assertEquals("all".right(), all.toShow(it))
        }
    }

    @Test
    fun `given a part when the rest is awaited then nothing is shown until it did not come`() {
        listOf(Running(), Finished()).forEach {
            assertEquals(null, part.toShow(it, showsPart = true))
        }
        assertEquals("part".right(), part.toShow(failed, showsPart = true))
        assertEquals("part".right(), part.toShow(Running(failed.failures), showsPart = true))
    }

    @Test
    fun `given a screen that needs all data when a part did not come then it is an error`() {
        assertEquals(gone.left(), part.toShow(failed))
        assertEquals(null, part.toShow(Running(failed.failures)))
        assertEquals(gone.left(), null.toShow<String>(failed))
    }

    @Test
    fun `given a rejected login when finished then it replaces the user's data`() {
        assertEquals(DomainError.Unauthorized.left(), all.toShow(rejected))
        val catalog = Finished(mapOf(DataPart.Beans to DomainError.Unauthorized))
        assertEquals("all".right(), all.toShow(catalog))
    }

    @Test
    fun `given all data without a row when refreshed then it is not found`() {
        assertEquals(null, nothing.toShow(Running()))
        assertEquals(DomainError.NotFound.left(), nothing.toShow(Finished()))
        assertEquals(gone.left(), nothing.toShow(failed))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `given a running refresh when started again then there is one request`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var requests = 0
        val refresh =
            Refresh(this) {
                requests++
                gate.await()
                failed.failures
            }
        refresh.start()
        advanceUntilIdle()
        refresh.start()
        assertEquals(Running(), refresh.status.value)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(failed to 1, refresh.status.value to requests)

        refresh.start()
        assertEquals(Running(failed.failures), refresh.status.value)
    }
}

package com.spiderbiggen.tazza.presentation.account

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeExportRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    private val auth = FakeAuthRepository()
    private val exports = FakeExportRepository()
    private val offline = FakeOfflineEdits()
    private val file = FakeFile()
    private val day = LocalDate(2026, 12, 24)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel() =
        AccountViewModel(auth, exports, offline, MapAccountUiState()) { day }
            .also {
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    it.state.collect {}
                }
                advanceUntilIdle()
            }

    @Test
    fun `given a login when shown then the name and the unsent edits are there`() = runTest {
        offline.edits.value = OfflineEdits(waiting = 2)

        val state = viewModel().state.value

        assertEquals("barista", state.username)
        assertEquals(2, state.unsent)
    }

    @Test
    fun `given each kind then the suggested name has the day and the extension`() = runTest {
        val names = ExportKind.entries.map(viewModel()::fileName)

        assertEquals(
            listOf(
                "tazza-$day.json",
                "tazza-brews-$day.csv",
                "tazza-photos-$day.zip",
            ),
            names,
        )
    }

    @Test
    fun `given a file when exported then all parts are in it after the edits are sent`() = runTest {
        val viewModel = viewModel()

        viewModel.export(ExportKind.Brews, file)
        viewModel.export(ExportKind.Photos, FakeFile())
        runCurrent()
        assertEquals(ExportKind.Brews, viewModel.state.value.exporting)
        advanceUntilIdle()

        assertEquals("one,two", file.content)
        assertEquals(true, file.isComplete)
        assertEquals(1, offline.sends)
        assertEquals(ExportKind.Brews, viewModel.state.value.saved)
        assertNull(viewModel.state.value.exporting)
    }

    @Test
    fun `given edits that cannot be sent when exported then nothing is written`() = runTest {
        offline.sendResult = DomainError.Unavailable().left()
        val viewModel = viewModel()

        viewModel.export(ExportKind.Everything, file)
        advanceUntilIdle()

        assertEquals("", file.content)
        assertEquals(false, file.isComplete)
        assertEquals(ErrorMessage.Unavailable, viewModel.state.value.exportError)
        assertNull(viewModel.state.value.saved)
    }

    @Test
    fun `given a connection that breaks when exported then the file is not complete`() = runTest {
        exports.result = DomainError.Unavailable().left()
        val viewModel = viewModel()

        viewModel.export(ExportKind.Photos, file)
        advanceUntilIdle()

        assertEquals(false, file.isComplete)
        assertEquals(ErrorMessage.Unavailable, viewModel.state.value.exportError)
    }

    @Test
    fun `given a full storage when exported then the file is to blame`() = runTest {
        val viewModel = viewModel()

        listOf(FakeFile(failsToWrite = true), FakeFile(failsToClose = true)).forEach {
            viewModel.export(ExportKind.Brews, it)
            advanceUntilIdle()

            assertEquals(ErrorMessage.FileNotSaved, viewModel.state.value.exportError)
            assertNull(viewModel.state.value.saved)
        }
    }

    @Test
    fun `given an expired login when logged in again then the error is gone`() = runTest {
        exports.result = DomainError.Unauthorized.left()
        val viewModel = viewModel()
        viewModel.export(ExportKind.Brews, file)
        advanceUntilIdle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.state.value.exportError)

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()

        assertNull(viewModel.state.value.exportError)
    }

    @Test
    fun `given a logout then the screen knows whether the server does too`() = runTest {
        for ((result, expected) in
            listOf(
                Unit.right() to Logout.Done,
                DomainError.Unavailable().left() to Logout.OnlyHere,
            )) {
            auth.logoutResult = result
            val viewModel = viewModel()

            viewModel.logout()
            advanceUntilIdle()

            assertEquals(expected, viewModel.state.value.logout)
            assertEquals(false, auth.isLoggedIn)
        }
    }

    @Test
    fun `given a browser that cannot reach the server when logging out then it can try again`() =
        runTest {
            auth.needsServerToLogOut = true
            auth.logoutResult = DomainError.Unavailable().left()
            val viewModel = viewModel()

            viewModel.logout()
            advanceUntilIdle()
            assertEquals(Logout.Failed, viewModel.state.value.logout)

            auth.logoutResult = Unit.right()
            viewModel.logout()
            advanceUntilIdle()
            assertEquals(Logout.Done, viewModel.state.value.logout)
        }

    private class FakeOfflineEdits : OfflineEditsRepository {
        override val edits = MutableStateFlow(OfflineEdits())
        var sendResult: Either<DomainError, Unit> = Unit.right()
        var sends = 0

        override suspend fun send(): Either<DomainError, Unit> {
            delay(1)
            sends++
            return sendResult
        }

        override suspend fun forgetRefused() = Unit
    }

    private class FakeFile(
        private val failsToWrite: Boolean = false,
        private val failsToClose: Boolean = false,
    ) : SavedFile {
        var content = ""
        var isComplete: Boolean? = null

        override suspend fun write(part: ByteArray) {
            check(!failsToWrite) { "full" }
            content += part.decodeToString()
        }

        override suspend fun close(isComplete: Boolean) {
            check(!failsToClose) { "full" }
            this.isComplete = isComplete
        }
    }
}

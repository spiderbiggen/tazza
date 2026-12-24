package com.spiderbiggen.tazza.data.offline

import androidx.work.Configuration
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.NoOfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SendEditsWorkerTest {
    private val context = RuntimeEnvironment.getApplication()
    private var sent: Either<DomainError, Unit> = Unit.right()

    @BeforeTest
    fun setUp() {
        val offline =
            object : OfflineEditsRepository by NoOfflineEdits {
                override suspend fun send() = sent
            }
        startKoin { modules(module { single<OfflineEditsRepository> { offline } }) }
    }

    @AfterTest fun tearDown() = stopKoin()

    @Test
    fun `given what sending gives when the worker runs then only a missing server is retried`() =
        runTest {
            val worker = TestListenableWorkerBuilder<SendEditsWorker>(context).build()

            assertEquals(Result.success(), worker.doWork())
            sent = DomainError.Unauthorized.left()
            assertEquals(Result.success(), worker.doWork())
            sent = DomainError.Unavailable().left()
            assertEquals(Result.retry(), worker.doWork())
        }

    @Test
    fun `given two edits when scheduled then one task waits for a network`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().build(),
        )
        val later = WorkManagerSendLater(context)

        later.schedule()
        later.schedule()

        val work = WorkManager.getInstance(context).getWorkInfosForUniqueWork("send-edits").get()
        val waiting = work.single { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(NetworkType.CONNECTED, waiting.constraints.requiredNetworkType)
    }
}

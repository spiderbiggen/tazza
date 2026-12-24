package com.spiderbiggen.tazza.data.offline

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

private const val WORK_NAME = "send-edits"

/** Sends the edits that wait. WorkManager makes it, so it takes what it needs from Koin. */
class SendEditsWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters), KoinComponent {
    override suspend fun doWork(): Result =
        get<OfflineEditsRepository>()
            .send()
            .fold(
                // Other errors, such as an expired login, need the user.
                ifLeft = {
                    if (it is DomainError.Unavailable) Result.retry() else Result.success()
                },
                ifRight = { Result.success() },
            )
}

/** Sends edits with WorkManager as soon as there is a network, also when the app is closed. */
class WorkManagerSendLater(private val context: Context) : SendLater {
    override fun schedule() {
        val request =
            OneTimeWorkRequestBuilder<SendEditsWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}

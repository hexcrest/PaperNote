package com.papernote.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.papernote.app.data.remote.AppwriteSyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class NoteSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val syncRepository: AppwriteSyncRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val syncResult = syncRepository.syncAll()
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }
}

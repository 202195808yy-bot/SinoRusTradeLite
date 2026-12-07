package com.sinorus.tradelite.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sinorus.tradelite.core.database.SyncLogDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val syncLogDao: SyncLogDao
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val pending = syncLogDao.getPendingOnce()
        pending.forEach { op ->
            syncLogDao.updateStatus(op.operationUid, "applied")
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "sinorus_tradelite_periodic_sync"
    }
}

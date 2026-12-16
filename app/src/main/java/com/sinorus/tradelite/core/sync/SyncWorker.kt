package com.sinorus.tradelite.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sinorus.tradelite.core.database.SyncLogDao
import com.sinorus.tradelite.core.network.SyncBatchRequestDto
import com.sinorus.tradelite.core.network.SyncOpDto
import com.sinorus.tradelite.core.network.TradeLiteApi
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val syncLogDao: SyncLogDao,
    private val api: TradeLiteApi
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val pending = syncLogDao.getPendingOnce()
        if (pending.isEmpty()) return Result.success()

        return try {
            val payload = SyncBatchRequestDto(
                operations = pending.map { op ->
                    SyncOpDto(
                        operationUid = op.operationUid,
                        entity = op.entity,
                        operation = op.operation.lowercase(),
                        baseVersion = 1,
                        payload = mapOf(
                            "order_number" to op.orderNumber,
                            "summary" to op.summary
                        ),
                        clientTs = op.clientTsIso
                    )
                }
            )
            val response = api.syncBatch(payload)
            if (response.isSuccessful) {
                val results = response.body()?.results.orEmpty()
                results.forEach { res ->
                    syncLogDao.updateStatus(res.operationUid, res.status)
                }
                Result.success()
            } else {
                Result.retry()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "sinorus_tradelite_periodic_sync"
    }
}

package com.sinorus.tradelite.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sinorus.tradelite.core.auth.SessionManager
import com.sinorus.tradelite.core.database.SyncLogDao
import com.sinorus.tradelite.core.database.SyncLogEntity
import com.sinorus.tradelite.core.network.MessageCreateBody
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
    private val api: TradeLiteApi,
    private val sessionManager: SessionManager
) : CoroutineWorker(appContext, params) {

    private fun detectMessageLangPair(text: String): Pair<String, String> = when {
        text.any { it.code in 0x4E00..0x9FFF } -> "zh-CN" to "ru-RU"
        text.any { it.code in 0x0400..0x04FF } -> "ru-RU" to "zh-CN"
        else -> "en" to "ru-RU"
    }

    override suspend fun doWork(): Result {
        val pending = syncLogDao.getPendingOnce()
        if (pending.isEmpty()) return Result.success()

        val (messageOps, otherOps) = pending.partition { op ->
            op.entity.equals("messages", ignoreCase = true) &&
                op.operation.equals("create", ignoreCase = true) &&
                op.orderNumber.startsWith("THREAD-")
        }

        val userId = sessionManager.session.value?.userId ?: 1L
        val replayedForAudit = mutableListOf<SyncLogEntity>()
        var hasRetryableFailure = false

        for (op in messageOps) {
            val threadId = op.orderNumber.removePrefix("THREAD-").toLongOrNull()
            val bodyText = op.summary.trim()
            if (threadId == null || threadId <= 0L || bodyText.isEmpty()) {
                syncLogDao.updateStatus(op.operationUid, "rejected")
                continue
            }
            val (srcLang, dstLang) = detectMessageLangPair(bodyText)
            try {
                val msgRes = api.sendMessage(MessageCreateBody(threadId, userId, bodyText, srcLang, dstLang))
                if (msgRes.isSuccessful && msgRes.body() != null) {
                    syncLogDao.updateStatus(op.operationUid, "applied")
                    replayedForAudit.add(op)
                } else {
                    hasRetryableFailure = true
                }
            } catch (_: Exception) {
                hasRetryableFailure = true
            }
        }

        val batchOps = otherOps + replayedForAudit
        if (batchOps.isEmpty()) {
            return if (hasRetryableFailure) Result.retry() else Result.success()
        }

        val otherOpUids = otherOps.map { it.operationUid }.toSet()
        return try {
            val payload = SyncBatchRequestDto(
                operations = batchOps.map { op ->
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
                    if (res.operationUid in otherOpUids) {
                        syncLogDao.updateStatus(res.operationUid, res.status)
                    }
                }
                if (hasRetryableFailure) Result.retry() else Result.success()
            } else if (otherOps.isNotEmpty()) {
                Result.retry()
            } else {
                if (hasRetryableFailure) Result.retry() else Result.success()
            }
        } catch (_: Exception) {
            if (otherOps.isNotEmpty() || hasRetryableFailure) Result.retry() else Result.success()
        }
    }

    companion object {
        const val WORK_NAME = "sinorus_tradelite_periodic_sync"
    }
}

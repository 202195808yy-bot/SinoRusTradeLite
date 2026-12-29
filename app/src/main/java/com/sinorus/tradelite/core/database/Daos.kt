package com.sinorus.tradelite.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeDao {
    @Query("SELECT * FROM requests ORDER BY id DESC")
    fun observeRequests(): Flow<List<RequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(item: RequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequests(items: List<RequestEntity>)

    @Query("SELECT * FROM orders ORDER BY id DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM order_stages WHERE orderId = :orderId ORDER BY id ASC")
    fun observeStages(orderId: Long): Flow<List<OrderStageEntity>>

    @Query("SELECT * FROM documents WHERE orderId = :orderId ORDER BY id ASC")
    fun observeDocuments(orderId: Long): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY id ASC")
    fun observeMessages(threadId: Long): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(items: List<OrderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStages(items: List<OrderStageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(items: List<DocumentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(items: List<MessageEntity>)

    @Query("SELECT * FROM requests ORDER BY id DESC")
    suspend fun getRequestsOnce(): List<RequestEntity>

    @Query("SELECT * FROM orders ORDER BY id DESC")
    suspend fun getOrdersOnce(): List<OrderEntity>

    @Query("SELECT * FROM order_stages ORDER BY orderId ASC, id ASC")
    suspend fun getAllStagesOnce(): List<OrderStageEntity>

    @Query("SELECT * FROM documents ORDER BY id DESC")
    suspend fun getAllDocumentsOnce(): List<DocumentEntity>

    @Query("SELECT * FROM message_threads ORDER BY id DESC")
    suspend fun getThreadsOnce(): List<MessageThreadEntity>

    @Query("SELECT * FROM messages ORDER BY id ASC")
    suspend fun getAllMessagesOnce(): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThreads(items: List<MessageThreadEntity>)

    @Query("DELETE FROM requests")
    suspend fun clearRequests()

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    @Query("DELETE FROM order_stages")
    suspend fun clearStages()

    @Query("DELETE FROM documents")
    suspend fun clearDocuments()

    @Query("DELETE FROM message_threads")
    suspend fun clearThreads()

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("UPDATE order_stages SET status = 'completed', actualDate = :date WHERE id = :stageId")
    suspend fun completeStage(stageId: Long, date: String)
}

@Dao
interface SyncLogDao {
    @Query("SELECT * FROM sync_log ORDER BY clientTsIso ASC")
    fun observeQueue(): Flow<List<SyncLogEntity>>

    @Query("SELECT * FROM sync_log WHERE status = 'pending' ORDER BY clientTsIso ASC")
    suspend fun getPendingOnce(): List<SyncLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: SyncLogEntity)

    @Query("UPDATE sync_log SET status = :status WHERE operationUid = :opUid")
    suspend fun updateStatus(opUid: String, status: String)

    @Query("DELETE FROM sync_log WHERE status = 'applied'")
    suspend fun clearApplied(): Int

    @Query("DELETE FROM sync_log")
    suspend fun clearAll()
}

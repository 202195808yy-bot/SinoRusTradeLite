package com.sinorus.tradelite.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey val id: Long,
    val clientUid: String?,
    val number: String,
    val title: String,
    val categoryCode: String,
    val qtyMin: Int,
    val qtyMax: Int,
    val unit: String,
    val currency: String,
    val incoterms: String,
    val deadline: String,
    val status: String,
    val version: Int = 1
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: Long,
    val number: String,
    val supplierName: String,
    val itemTitle: String,
    val totalAmount: Double,
    val currency: String,
    val status: String,
    val version: Int = 1
)

@Entity(tableName = "order_stages")
data class OrderStageEntity(
    @PrimaryKey val id: Long,
    val orderId: Long,
    val stageCode: String,
    val title: String,
    val plannedDate: String,
    val actualDate: String?,
    val status: String,
    val version: Int = 1
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: Long,
    val orderId: Long,
    val typeCode: String,
    val title: String,
    val status: String,
    val expiresAt: String?
)

@Entity(tableName = "message_threads")
data class MessageThreadEntity(
    @PrimaryKey val id: Long,
    val orderNumber: String,
    val subject: String
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: Long,
    val threadId: Long,
    val senderName: String,
    val bodyOriginal: String,
    val bodyTranslated: String
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val body: String,
    val isRead: Boolean
)

@Entity(tableName = "sync_log")
data class SyncLogEntity(
    @PrimaryKey val operationUid: String,
    val entity: String,
    val orderNumber: String,
    val operation: String,
    val summary: String,
    val clientTsIso: String,
    val status: String = "pending"
)

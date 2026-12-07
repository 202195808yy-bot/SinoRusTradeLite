package com.sinorus.tradelite.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RequestEntity::class,
        OrderEntity::class,
        OrderStageEntity::class,
        DocumentEntity::class,
        MessageThreadEntity::class,
        MessageEntity::class,
        NotificationEntity::class,
        SyncLogEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class TradeLiteDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao
    abstract fun syncLogDao(): SyncLogDao
}

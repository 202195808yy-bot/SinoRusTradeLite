package com.sinorus.tradelite.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sinorus.tradelite.core.database.SyncLogDao
import com.sinorus.tradelite.core.database.TradeDao
import com.sinorus.tradelite.core.database.TradeLiteDatabase
import com.sinorus.tradelite.core.network.TradeLiteApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private const val DEFAULT_BASE_URL = "https://api.sinorus-tradelite.local/"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TradeLiteDatabase =
        Room.databaseBuilder(context, TradeLiteDatabase::class.java, "tradelite.db")
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Pre-populate realistic Room SQLite demo data matching Figures 15–23
                    db.execSQL("INSERT INTO orders VALUES (1, 'TR-2026-0418', '黑龙江纺织 (Хэйлунцзян Текстиль)', '二级棉纤维 (Хлопковое волокно, сорт 2)', 82300.0, 'CNY', 'in_progress', 1)")
                    db.execSQL("INSERT INTO order_stages VALUES (1, 1, 'SPEC_SIGNED', '1. 规格确认与签约', '2026-11-01', '2026-11-01', 'completed', 1)")
                    db.execSQL("INSERT INTO order_stages VALUES (2, 1, 'PRODUCTION', '2. 生产备货', '2026-11-05', '2026-11-05', 'completed', 1)")
                    db.execSQL("INSERT INTO order_stages VALUES (3, 1, 'PACKING', '3. 打包贴标 (PL-2026-0917)', '2026-11-10', NULL, 'in_progress', 1)")
                    db.execSQL("INSERT INTO order_stages VALUES (4, 1, 'DISPATCHED', '4. 批次发运', '2026-11-15', NULL, 'pending', 1)")
                    db.execSQL("INSERT INTO order_stages VALUES (5, 1, 'CUSTOMS', '5. 口岸报关 (后贝加尔斯克)', '2026-11-18', NULL, 'pending', 1)")
                    db.execSQL("INSERT INTO order_stages VALUES (6, 1, 'DELIVERED', '6. 目的地仓库签收 (弗拉基米尔)', '2026-11-22', NULL, 'pending', 1)")
                    db.execSQL("INSERT INTO sync_log VALUES ('op-001', 'order_stages', 'TR-2026-0402', 'INSERT', '阶段「货物打包与贴标检验已完成」', '12:04', 'pending')")
                    db.execSQL("INSERT INTO sync_log VALUES ('op-002', 'documents', 'TR-2026-0397', 'INSERT', '商业发票扫描件 (invoice_0397.jpg · 1.8 MB)', '12:11', 'pending')")
                    db.execSQL("INSERT INTO sync_log VALUES ('op-003', 'payments', 'TR-2026-0391', 'UPDATE', '账单 INV-0391 · 确认收款金额 ¥ 86 400', '12:18', 'pending')")
                }
            })
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideTradeDao(db: TradeLiteDatabase): TradeDao = db.tradeDao()
    @Provides fun provideSyncLogDao(db: TradeLiteDatabase): SyncLogDao = db.syncLogDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(DEFAULT_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideTradeLiteApi(retrofit: Retrofit): TradeLiteApi =
        retrofit.create(TradeLiteApi::class.java)
}

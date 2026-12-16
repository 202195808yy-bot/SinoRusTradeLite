package com.sinorus.tradelite.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sinorus.tradelite.core.auth.SessionManager
import com.sinorus.tradelite.core.database.SyncLogDao
import com.sinorus.tradelite.core.database.TradeDao
import com.sinorus.tradelite.core.database.TradeLiteDatabase
import com.sinorus.tradelite.core.network.AuthAndHostInterceptor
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

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TradeLiteDatabase =
        Room.databaseBuilder(context, TradeLiteDatabase::class.java, "tradelite.db")
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Initial local cache seed before first server pull
                    db.execSQL("INSERT INTO orders VALUES (1, 'TR-2026-0418', 'Хэйлунцзян Текстиль (黑龙江纺织)', 'Хлопковое волокно, сорт 2 (二级棉纤维)', 82300.0, 'CNY', 'in_progress', 1)")
                }
            })
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideTradeDao(db: TradeLiteDatabase): TradeDao = db.tradeDao()
    @Provides fun provideSyncLogDao(db: TradeLiteDatabase): SyncLogDao = db.syncLogDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(authAndHostInterceptor: AuthAndHostInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(authAndHostInterceptor)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(SessionManager.DEFAULT_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideTradeLiteApi(retrofit: Retrofit): TradeLiteApi =
        retrofit.create(TradeLiteApi::class.java)
}

package com.sinorus.tradelite.core.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sinorus.tradelite.BuildConfig
import com.sinorus.tradelite.MainActivity
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.network.DeviceTokenRegisterBody
import com.sinorus.tradelite.core.network.DeviceTokenUnregisterBody
import com.sinorus.tradelite.core.network.TradeLiteApi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * N9 — Android Push Notification & FCM Token Manager.
 *
 * Responsibilities:
 * 1. Creates the high-priority Android NotificationChannel (`tradelite_realtime`) matching
 *    the backend N9 FCM HTTP v1 `android.notification.channel_id`.
 * 2. Persists and syncs the device push token (`POST /api/v1/devices/register-token/` on login,
 *    `POST /api/v1/devices/unregister-token/` on logout). When Firebase `onNewToken(token)` is
 *    wired in a Firebase-configured build, calling [onNewFcmToken] immediately updates and
 *    re-registers the real FCM registration token.
 * 3. Renders native Android system notifications for incoming real-time trade messages and
 *    order alerts (safely honoring Android 13+ `POST_NOTIFICATIONS` permission).
 */
@Singleton
class TradePushManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: TradeLiteApi
) {
    companion object {
        const val CHANNEL_ID = "tradelite_realtime"
        private const val CHANNEL_NAME = "SinoRus TradeLite Alerts"
        private const val PREFS_NAME = "tradelite_push_prefs"
        private const val KEY_PUSH_TOKEN = "fcm_push_token"
        private const val TAG = "TradePushManager"
    }

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val notifSeq = AtomicInteger(1000)

    init {
        ensureNotificationChannel()
    }

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time trade messages, order updates and customs notifications"
                enableVibration(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun getOrCreatePushToken(): String {
        val existing = prefs.getString(KEY_PUSH_TOKEN, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "fcm-android-${UUID.randomUUID()}"
        prefs.edit().putString(KEY_PUSH_TOKEN, generated).apply()
        return generated
    }

    suspend fun onNewFcmToken(newToken: String) {
        val clean = newToken.trim()
        if (clean.isEmpty()) return
        prefs.edit().putString(KEY_PUSH_TOKEN, clean).apply()
        registerCurrentToken()
    }

    suspend fun registerCurrentToken() {
        val token = getOrCreatePushToken()
        runCatching {
            val resp = api.registerDeviceToken(
                DeviceTokenRegisterBody(
                    pushToken = token,
                    platform = "android",
                    osVersion = "Android ${Build.VERSION.RELEASE}",
                    appVersion = BuildConfig.VERSION_NAME
                )
            )
            if (!resp.isSuccessful) {
                Log.w(TAG, "Device push token registration failed: HTTP ${resp.code()}")
            }
        }.onFailure { err ->
            Log.w(TAG, "Device push token registration skipped: ${err.message}")
        }
    }

    suspend fun unregisterCurrentToken() {
        val token = prefs.getString(KEY_PUSH_TOKEN, null) ?: return
        runCatching {
            api.unregisterDeviceToken(DeviceTokenUnregisterBody(pushToken = token))
        }.onFailure { err ->
            Log.w(TAG, "Device push token unregistration skipped: ${err.message}")
        }
    }

    fun showSystemNotification(
        title: String,
        body: String,
        orderId: Long? = null,
        notificationId: Int = notifSeq.incrementAndGet()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (orderId != null) putExtra("order_id", orderId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "SinoRus TradeLite" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }.onFailure { err ->
            Log.w(TAG, "Failed to post system notification: ${err.message}")
        }
    }
}

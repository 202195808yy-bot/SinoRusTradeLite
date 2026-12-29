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
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.sinorus.tradelite.BuildConfig
import com.sinorus.tradelite.MainActivity
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.network.DeviceTokenRegisterBody
import com.sinorus.tradelite.core.network.DeviceTokenUnregisterBody
import com.sinorus.tradelite.core.network.TradeLiteApi
import com.sinorus.tradelite.core.pickByLang
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalTime
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class IncomingPushEvent(
    val title: String,
    val body: String,
    val orderId: Long?,
    val ntype: String,
    val ts: Long = System.currentTimeMillis()
)

data class PushStatusSnapshot(
    val hasPermission: Boolean = true,
    val fcmConfigured: Boolean = false,
    val isRealFcmToken: Boolean = false,
    val tokenPreview: String = "",
    val tokenSynced: Boolean = false,
    val subscribedTopic: String? = null,
    val notifyMessages: Boolean = true,
    val notifyOrders: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartMinutes: Int = 22 * 60,
    val quietEndMinutes: Int = 8 * 60
)

/**
 * N9 — Android Push Notification & FCM Token Manager.
 *
 * Responsibilities:
 * 1. Creates the high-priority Android NotificationChannel (`tradelite_realtime`) matching
 *    the backend N9 FCM HTTP v1 `android.notification.channel_id`.
 * 2. Automatically uses real Firebase FCM registration tokens + `user_<id>` topic subscription
 *    when `app/google-services.json` is configured, and gracefully falls back to WSS + native
 *    local notifications with a stable device push token otherwise.
 * 3. Persists UC-12 notification category toggles & quiet hours (22:00–08:00), honors Android 13+
 *    `POST_NOTIFICATIONS`, uses the custom monochrome brand icon, and passes deep-link extras.
 */
@Singleton
class TradePushManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: TradeLiteApi
) {
    companion object {
        const val CHANNEL_ID = "tradelite_realtime"
        const val EXTRA_ORDER_ID = "order_id"
        const val EXTRA_NTYPE = "ntype"

        private const val CHANNEL_NAME = "SinoRus TradeLite Alerts"
        private const val PREFS_NAME = "tradelite_push_prefs"
        private const val KEY_PUSH_TOKEN = "fcm_push_token"
        private const val KEY_TOKEN_IS_REAL = "token_is_real_fcm"
        private const val KEY_TOKEN_SYNCED = "token_synced"
        private const val KEY_SUBSCRIBED_TOPIC = "subscribed_topic"
        private const val KEY_NOTIFY_MESSAGES = "notify_messages"
        private const val KEY_NOTIFY_ORDERS = "notify_orders"
        private const val KEY_QUIET_HOURS = "quiet_hours_enabled"
        private const val KEY_QUIET_START_MIN = "quiet_start_min"
        private const val KEY_QUIET_END_MIN = "quiet_end_min"
        private const val DEFAULT_QUIET_START_MIN = 22 * 60
        private const val DEFAULT_QUIET_END_MIN = 8 * 60
        private const val BRAND_BLUE_COLOR = 0xFF1D4ED8.toInt()
        private const val TAG = "TradePushManager"
    }

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val notifSeq = AtomicInteger(1000)
    private val recentAlerts = LinkedHashMap<String, Long>()

    @Volatile
    var isAppInForeground: Boolean = false
        private set

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
    }

    fun isRealFcmActive(): Boolean {
        val st = _statusFlow.value
        return st.fcmConfigured && st.isRealFcmToken && st.tokenSynced
    }

    fun shouldAllowAlert(ntype: String): Boolean {
        val isChat = ntype.equals("new_message", ignoreCase = true)
        if (isChat && !prefs.getBoolean(KEY_NOTIFY_MESSAGES, true)) return false
        if (!isChat && !prefs.getBoolean(KEY_NOTIFY_ORDERS, true)) return false
        return !isInQuietHoursNow()
    }

    private fun buildDedupKeys(orderId: Long?, ntype: String, body: String): List<String> {
        val oid = orderId?.takeIf { it > 0L } ?: 0L
        val cat = if (ntype.equals("new_message", ignoreCase = true)) "chat" else ntype.lowercase()
        val trimmed = body.trim()
        val keys = ArrayList<String>(2)
        keys.add("$oid|$cat|${trimmed.take(80)}")
        val colonIdx = trimmed.indexOf(": ")
        if (colonIdx in 1..60) {
            val stripped = trimmed.substring(colonIdx + 2).trim().take(80)
            if (stripped.isNotEmpty()) {
                keys.add("$oid|$cat|$stripped")
            }
        }
        return keys
    }

    fun shouldEmitAlert(
        orderId: Long?,
        ntype: String,
        body: String,
        windowMs: Long = 12_000L
    ): Boolean {
        val now = System.currentTimeMillis()
        val keys = buildDedupKeys(orderId, ntype, body)
        synchronized(recentAlerts) {
            val iter = recentAlerts.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                if (now - entry.value > windowMs) {
                    iter.remove()
                }
            }
            val alreadySeen = keys.any { recentAlerts.containsKey(it) }
            for (k in keys) {
                recentAlerts[k] = now
            }
            return !alreadySeen
        }
    }

    private val _statusFlow = MutableStateFlow(buildStatusSnapshot())
    val statusFlow: StateFlow<PushStatusSnapshot> = _statusFlow.asStateFlow()

    private val _incomingEvents = MutableSharedFlow<IncomingPushEvent>(extraBufferCapacity = 16)
    val incomingEvents: SharedFlow<IncomingPushEvent> = _incomingEvents.asSharedFlow()

    fun notifyForegroundPushReceived(title: String, body: String, orderId: Long?, ntype: String) {
        _incomingEvents.tryEmit(
            IncomingPushEvent(title = title, body = body, orderId = orderId, ntype = ntype)
        )
    }

    init {
        ensureNotificationChannel()
        emitStatus()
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
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isFirebaseConfigured(): Boolean = runCatching {
        FirebaseApp.getApps(context).isNotEmpty()
    }.getOrDefault(false)

    private fun maskToken(token: String?): String {
        val clean = token?.trim().orEmpty()
        if (clean.isEmpty()) return ""
        return if (clean.length <= 18) clean else "${clean.take(12)}…${clean.takeLast(6)}"
    }

    private fun buildStatusSnapshot(): PushStatusSnapshot {
        val storedToken = prefs.getString(KEY_PUSH_TOKEN, null)
        return PushStatusSnapshot(
            hasPermission = hasNotificationPermission(),
            fcmConfigured = isFirebaseConfigured(),
            isRealFcmToken = prefs.getBoolean(KEY_TOKEN_IS_REAL, false),
            tokenPreview = maskToken(storedToken),
            tokenSynced = prefs.getBoolean(KEY_TOKEN_SYNCED, false),
            subscribedTopic = prefs.getString(KEY_SUBSCRIBED_TOPIC, null),
            notifyMessages = prefs.getBoolean(KEY_NOTIFY_MESSAGES, true),
            notifyOrders = prefs.getBoolean(KEY_NOTIFY_ORDERS, true),
            quietHoursEnabled = prefs.getBoolean(KEY_QUIET_HOURS, false),
            quietStartMinutes = prefs.getInt(KEY_QUIET_START_MIN, DEFAULT_QUIET_START_MIN).coerceIn(0, 1439),
            quietEndMinutes = prefs.getInt(KEY_QUIET_END_MIN, DEFAULT_QUIET_END_MIN).coerceIn(0, 1439)
        )
    }

    private fun emitStatus() {
        _statusFlow.value = buildStatusSnapshot()
    }

    fun refreshPermissionStatus() {
        emitStatus()
    }

    fun setNotifyMessages(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_MESSAGES, enabled).apply()
        emitStatus()
    }

    fun setNotifyOrders(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_ORDERS, enabled).apply()
        emitStatus()
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_QUIET_HOURS, enabled).apply()
        emitStatus()
    }

    fun setQuietHoursRange(startMinutes: Int, endMinutes: Int) {
        prefs.edit()
            .putInt(KEY_QUIET_START_MIN, startMinutes.coerceIn(0, 1439))
            .putInt(KEY_QUIET_END_MIN, endMinutes.coerceIn(0, 1439))
            .apply()
        emitStatus()
    }

    fun getOrCreatePushToken(): String {
        val existing = prefs.getString(KEY_PUSH_TOKEN, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "fcm-android-${UUID.randomUUID()}"
        prefs.edit()
            .putString(KEY_PUSH_TOKEN, generated)
            .putBoolean(KEY_TOKEN_IS_REAL, false)
            .apply()
        emitStatus()
        return generated
    }

    private suspend fun fetchFirebaseTokenOrNull(): String? {
        if (!isFirebaseConfigured()) return null
        return withTimeoutOrNull(4000L) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    FirebaseMessaging.getInstance().token
                        .addOnSuccessListener { token ->
                            if (cont.isActive) cont.resume(token?.takeIf { it.isNotBlank() })
                        }
                        .addOnFailureListener { err ->
                            Log.w(TAG, "FCM token fetch failed: ${err.message}")
                            if (cont.isActive) cont.resume(null)
                        }
                }.onFailure { err ->
                    Log.w(TAG, "FCM token call unavailable: ${err.message}")
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    suspend fun onNewFcmToken(newToken: String) {
        val clean = newToken.trim()
        if (clean.isEmpty()) return
        prefs.edit()
            .putString(KEY_PUSH_TOKEN, clean)
            .putBoolean(KEY_TOKEN_IS_REAL, true)
            .putBoolean(KEY_TOKEN_SYNCED, false)
            .apply()
        emitStatus()
        registerCurrentToken()
    }

    suspend fun registerCurrentToken(userId: Long? = null): Boolean {
        val realToken = fetchFirebaseTokenOrNull()
        val token = if (!realToken.isNullOrBlank()) {
            prefs.edit()
                .putString(KEY_PUSH_TOKEN, realToken)
                .putBoolean(KEY_TOKEN_IS_REAL, true)
                .apply()
            realToken
        } else {
            getOrCreatePushToken()
        }

        if (isFirebaseConfigured() && userId != null && userId > 0L) {
            val topic = "user_$userId"
            val prevTopic = prefs.getString(KEY_SUBSCRIBED_TOPIC, null)
            runCatching {
                if (!prevTopic.isNullOrBlank() && prevTopic != topic) {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic(prevTopic)
                }
                FirebaseMessaging.getInstance().subscribeToTopic(topic)
                prefs.edit().putString(KEY_SUBSCRIBED_TOPIC, topic).apply()
            }.onFailure { err ->
                Log.w(TAG, "FCM topic subscribe skipped: ${err.message}")
            }
        }

        val synced = runCatching {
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
            resp.isSuccessful
        }.onFailure { err ->
            Log.w(TAG, "Device push token registration skipped: ${err.message}")
        }.getOrDefault(false)

        prefs.edit().putBoolean(KEY_TOKEN_SYNCED, synced).apply()
        emitStatus()
        return synced
    }

    suspend fun unregisterCurrentToken(userId: Long? = null) {
        val token = prefs.getString(KEY_PUSH_TOKEN, null)
        if (!token.isNullOrBlank()) {
            withTimeoutOrNull(1500L) {
                runCatching {
                    api.unregisterDeviceToken(DeviceTokenUnregisterBody(pushToken = token))
                }.onFailure { err ->
                    Log.w(TAG, "Device push token unregistration skipped: ${err.message}")
                }
            }
        }
        val topic = prefs.getString(KEY_SUBSCRIBED_TOPIC, null)
            ?: userId?.takeIf { it > 0L }?.let { "user_$it" }
        if (isFirebaseConfigured() && !topic.isNullOrBlank()) {
            runCatching {
                FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
            }.onFailure { err ->
                Log.w(TAG, "FCM topic unsubscribe skipped: ${err.message}")
            }
        }
        prefs.edit()
            .putBoolean(KEY_TOKEN_SYNCED, false)
            .remove(KEY_SUBSCRIBED_TOPIC)
            .apply()
        emitStatus()
    }

    private fun isInQuietHoursNow(): Boolean {
        if (!prefs.getBoolean(KEY_QUIET_HOURS, false)) return false
        val start = prefs.getInt(KEY_QUIET_START_MIN, DEFAULT_QUIET_START_MIN).coerceIn(0, 1439)
        val end = prefs.getInt(KEY_QUIET_END_MIN, DEFAULT_QUIET_END_MIN).coerceIn(0, 1439)
        if (start == end) return true // 24h quiet mode
        val nowMin = runCatching {
            val t = LocalTime.now()
            t.hour * 60 + t.minute
        }.getOrDefault(12 * 60)
        return if (start > end) {
            nowMin >= start || nowMin < end // Overnight range (e.g. 22:00 -> 08:00)
        } else {
            nowMin in start until end // Same-day range (e.g. 12:30 -> 14:00)
        }
    }

    fun showSystemNotification(
        title: String,
        body: String,
        orderId: Long? = null,
        ntype: String = "info",
        bypassQuietHours: Boolean = false,
        notificationId: Int = notifSeq.incrementAndGet()
    ) {
        if (!hasNotificationPermission()) return

        if (!bypassQuietHours && !shouldAllowAlert(ntype)) return

        ensureNotificationChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (orderId != null && orderId > 0L) putExtra(EXTRA_ORDER_ID, orderId)
            putExtra(EXTRA_NTYPE, ntype)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val validOrderId = orderId?.takeIf { it > 0L }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tradelite)
            .setColor(BRAND_BLUE_COLOR)
            .setContentTitle(title.ifBlank { "SinoRus TradeLite" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(
                if (ntype.equals("new_message", ignoreCase = true)) {
                    NotificationCompat.CATEGORY_MESSAGE
                } else {
                    NotificationCompat.CATEGORY_STATUS
                }
            )
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .apply {
                if (validOrderId != null) {
                    addExtras(
                        android.os.Bundle().apply {
                            putLong(EXTRA_ORDER_ID, validOrderId)
                        }
                    )
                }
            }
            .build()

        val tag = validOrderId?.let { "order_$it" }
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            if (tag != null) {
                nm.notify(tag, notificationId, notification)
            } else {
                nm.notify(notificationId, notification)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to post system notification: ${err.message}")
        }
    }

    fun clearAllSystemNotifications() {
        runCatching {
            NotificationManagerCompat.from(context).cancelAll()
        }.onFailure { err ->
            Log.w(TAG, "Failed to clear all notifications: ${err.message}")
        }
    }

    fun clearNotificationsForOrder(orderId: Long?, orderNumber: String? = null) {
        val validOrderId = orderId?.takeIf { it > 0L }
        val normalizedOrderNum = orderNumber?.trim()?.takeIf { it.isNotEmpty() }
        if (validOrderId == null && normalizedOrderNum == null) {
            clearAllSystemNotifications()
            return
        }
        val targetTag = validOrderId?.let { "order_$it" }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return@runCatching
            for (sbn in nm.activeNotifications) {
                val extras = sbn.notification?.extras
                val matchTag = targetTag != null && sbn.tag == targetTag
                val matchOrderId = validOrderId != null &&
                    extras?.getLong(EXTRA_ORDER_ID, -1L) == validOrderId
                val matchOrderNum = if (normalizedOrderNum != null && extras != null) {
                    val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
                    val text = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
                    val bigText = extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
                    title.contains(normalizedOrderNum, ignoreCase = true) ||
                        text.contains(normalizedOrderNum, ignoreCase = true) ||
                        bigText.contains(normalizedOrderNum, ignoreCase = true)
                } else {
                    false
                }
                if (matchTag || matchOrderId || matchOrderNum) {
                    nm.cancel(sbn.tag, sbn.id)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to clear notifications for order $orderId: ${err.message}")
        }
    }

    fun sendTestNotification(lang: String, orderId: Long? = null): Boolean {
        if (!hasNotificationPermission()) return false
        val title = pickByLang(
            lang,
            "SinoRus TradeLite · 推送测试",
            "SinoRus TradeLite · Тест уведомлений",
            "SinoRus TradeLite · Push Test"
        )
        val body = pickByLang(
            lang,
            "通知通道 tradelite_realtime 正常，点击可直达双语会话",
            "Канал tradelite_realtime активен. Нажмите, чтобы открыть чат сделки",
            "Channel tradelite_realtime is active. Tap to open deal chat"
        )
        showSystemNotification(
            title = title,
            body = body,
            orderId = orderId,
            ntype = "new_message",
            bypassQuietHours = true
        )
        return true
    }
}

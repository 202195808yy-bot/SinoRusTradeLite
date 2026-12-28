package com.sinorus.tradelite.core.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Real Firebase Cloud Messaging (FCM) receiver service.
 * Activates automatically whenever `app/google-services.json` is present in the build.
 */
@AndroidEntryPoint
class TradeFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var pushManager: TradePushManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            pushManager.onNewFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title
            ?.takeIf { it.isNotBlank() }
            ?: data["title"]?.takeIf { it.isNotBlank() }
            ?: "SinoRus TradeLite"
        val body = message.notification?.body
            ?.takeIf { it.isNotBlank() }
            ?: data["body"].orEmpty()
        val orderId = data["order_id"]?.toLongOrNull()?.takeIf { it > 0L }
        val ntype = data["ntype"]?.takeIf { it.isNotBlank() } ?: "info"

        if (body.isNotBlank() || title.isNotBlank()) {
            if (pushManager.isAppInForeground) {
                pushManager.notifyForegroundPushReceived(
                    title = title,
                    body = body,
                    orderId = orderId,
                    ntype = ntype
                )
            } else if (pushManager.shouldEmitAlert(orderId, ntype, body)) {
                pushManager.showSystemNotification(
                    title = title,
                    body = body,
                    orderId = orderId,
                    ntype = ntype
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

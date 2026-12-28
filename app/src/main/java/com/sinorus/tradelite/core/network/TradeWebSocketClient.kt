package com.sinorus.tradelite.core.network

import android.util.Log
import com.sinorus.tradelite.core.auth.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

enum class WsConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

sealed class WsTradeEvent {
    data class Connected(val userId: Long, val username: String) : WsTradeEvent()
    data class NewMessage(
        val messageId: Long = 0L,
        val senderId: Long = 0L,
        val threadId: Long,
        val orderId: Long,
        val orderNumber: String,
        val senderName: String,
        val bodyOriginal: String,
        val bodyTranslated: String
    ) : WsTradeEvent()
    data class Notification(
        val title: String,
        val body: String,
        val orderId: Long,
        val ntype: String = "info"
    ) : WsTradeEvent()
    data class Pong(val ts: Long) : WsTradeEvent()
}

/**
 * Real-time WSS (:443) WebSocket client connecting N1/N2 Android -> N3 nginx -> N4 ASGI (/ws/updates/).
 * Uses existing OkHttpClient and SessionManager JWT access token with automatic exponential backoff.
 */
@Singleton
class TradeWebSocketClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val sessionManager: SessionManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Dedicated WebSocket client with infinite read timeout + native OkHttp ping so idle WSS stays alive
    private val wsOkHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .readTimeout(0, java.util.concurrent.TimeUnit.MILLISECONDS)
            .pingInterval(20, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    private val _state = MutableStateFlow(WsConnectionState.DISCONNECTED)
    val state: StateFlow<WsConnectionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<WsTradeEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<WsTradeEvent> = _events.asSharedFlow()

    @Volatile
    private var webSocket: WebSocket? = null
    @Volatile
    private var shouldReconnect: Boolean = false
    private var reconnectAttempt: Int = 0
    private var reconnectJob: Job? = null
    private var pingJob: Job? = null

    fun connect() {
        val token = sessionManager.getAccessToken()
        if (token.isNullOrBlank() || token.startsWith("demo-")) {
            disconnect()
            return
        }
        shouldReconnect = true
        if (_state.value == WsConnectionState.CONNECTED || _state.value == WsConnectionState.CONNECTING) {
            return
        }
        openSocket(token)
    }

    fun disconnect() {
        shouldReconnect = false
        reconnectJob?.cancel()
        pingJob?.cancel()
        reconnectAttempt = 0
        webSocket?.close(1000, "client_logout")
        webSocket = null
        _state.value = WsConnectionState.DISCONNECTED
    }

    fun subscribeOrder(orderId: Long) {
        val payload = JSONObject()
            .put("type", "subscribe")
            .put("order_id", orderId)
            .toString()
        webSocket?.send(payload)
    }

    private fun buildWsUrl(token: String): String {
        val base = sessionManager.getBaseUrl().trimEnd('/')
        val wsBase = when {
            base.startsWith("https://") -> "wss://" + base.removePrefix("https://")
            base.startsWith("http://") -> "ws://" + base.removePrefix("http://")
            else -> "wss://$base"
        }
        return "$wsBase/ws/updates/?token=$token"
    }

    private fun openSocket(token: String) {
        _state.value = WsConnectionState.CONNECTING
        val url = buildWsUrl(token)
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .build()

        webSocket = wsOkHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                reconnectAttempt = 0
                _state.value = WsConnectionState.CONNECTED
                startHeartbeat(ws)
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleIncoming(text)
            }

            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                ws.close(1000, null)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                pingJob?.cancel()
                webSocket = null
                _state.value = WsConnectionState.DISCONNECTED
                if (code != 4401 && shouldReconnect) {
                    scheduleReconnect()
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                Log.d(TAG, "WSS failure: ${t.message}")
                pingJob?.cancel()
                webSocket = null
                _state.value = WsConnectionState.DISCONNECTED
                if (shouldReconnect) {
                    scheduleReconnect()
                }
            }
        })
    }

    private fun startHeartbeat(ws: WebSocket) {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (_state.value == WsConnectionState.CONNECTED) {
                delay(25_000L)
                ws.send("""{"type":"ping"}""")
            }
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        val backoffMs = (3_000L shl reconnectAttempt.coerceAtMost(3)).coerceAtMost(30_000L)
        reconnectAttempt++
        reconnectJob = scope.launch {
            delay(backoffMs)
            val token = sessionManager.getAccessToken()
            if (shouldReconnect && !token.isNullOrBlank() && !token.startsWith("demo-")) {
                openSocket(token)
            }
        }
    }

    private fun handleIncoming(text: String) {
        try {
            val json = JSONObject(text)
            when (json.optString("type")) {
                "connected" -> _events.tryEmit(
                    WsTradeEvent.Connected(
                        userId = json.optLong("user_id", 0L),
                        username = json.optString("username", "")
                    )
                )
                "new_message" -> _events.tryEmit(
                    WsTradeEvent.NewMessage(
                        messageId = json.optLong("id", 0L),
                        senderId = json.optLong("sender_id", 0L),
                        threadId = json.optLong("thread_id", 0L),
                        orderId = json.optLong("order_id", 0L),
                        orderNumber = json.optString("order_number", ""),
                        senderName = json.optString("sender_name", ""),
                        bodyOriginal = json.optString("body_original", ""),
                        bodyTranslated = json.optString("body_translated", "")
                    )
                )
                "notification" -> _events.tryEmit(
                    WsTradeEvent.Notification(
                        title = json.optString("title", ""),
                        body = json.optString("body", ""),
                        orderId = json.optLong("order_id", 0L),
                        ntype = json.optString("ntype", "info")
                    )
                )
                "pong" -> _events.tryEmit(WsTradeEvent.Pong(json.optLong("ts", 0L)))
            }
        } catch (e: Exception) {
            Log.d(TAG, "Malformed WS JSON: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "TradeWebSocketClient"
    }
}

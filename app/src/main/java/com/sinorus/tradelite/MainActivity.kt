package com.sinorus.tradelite

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.TradeLiteTheme
import com.sinorus.tradelite.core.push.TradePushManager
import com.sinorus.tradelite.navigation.AppNavGraph
import com.sinorus.tradelite.ui.TradeAppViewModel
import com.sinorus.tradelite.ui.auth.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    private val tradeViewModel: TradeAppViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.init(this)
        handleNotificationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )
        setContent {
            val langTag by LocaleHelper.currentLang.collectAsState()
            val localizedContext = remember(langTag) {
                LocaleHelper.createLocalizedContext(this@MainActivity, langTag)
            }
            val localizedConfig = remember(langTag) {
                localizedContext.resources.configuration
            }
            val localizedResources = remember(localizedContext) {
                localizedContext.resources
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalResources provides localizedResources,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                TradeLiteTheme {
                    AppNavGraph(
                        authViewModel = authViewModel,
                        sharedViewModel = tradeViewModel
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        tradeViewModel.setAppInForeground(true)
    }

    override fun onStop() {
        tradeViewModel.setAppInForeground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val extras = intent?.extras ?: return
        // FCM HTTP v1 delivers all `data` payload values as String; local PendingIntents pass Long
        @Suppress("DEPRECATION")
        val orderId = when (val raw = extras.get(TradePushManager.EXTRA_ORDER_ID)) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: -1L
            else -> -1L
        }
        val ntype = extras.getString(TradePushManager.EXTRA_NTYPE).orEmpty().trim()
        val isFcmTap = extras.containsKey("google.message_id") || extras.containsKey("gcm.message_id")
        if (orderId > 0L || ntype.isNotBlank() || isFcmTap) {
            tradeViewModel.onPushNotificationOpened(
                orderId = orderId.takeIf { it > 0L },
                ntype = ntype.ifBlank { if (isFcmTap) "new_message" else "info" }
            )
            intent.removeExtra(TradePushManager.EXTRA_ORDER_ID)
            intent.removeExtra(TradePushManager.EXTRA_NTYPE)
            intent.removeExtra("google.message_id")
            intent.removeExtra("gcm.message_id")
        }
    }
}

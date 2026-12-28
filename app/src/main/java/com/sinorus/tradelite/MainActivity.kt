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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val orderId = intent.getLongExtra(TradePushManager.EXTRA_ORDER_ID, -1L)
        val ntype = intent.getStringExtra(TradePushManager.EXTRA_NTYPE).orEmpty()
        if (orderId > 0L || ntype.isNotBlank()) {
            tradeViewModel.onPushNotificationOpened(
                orderId = orderId.takeIf { it > 0L },
                ntype = ntype.ifBlank { "info" }
            )
            intent.removeExtra(TradePushManager.EXTRA_ORDER_ID)
            intent.removeExtra(TradePushManager.EXTRA_NTYPE)
        }
    }
}

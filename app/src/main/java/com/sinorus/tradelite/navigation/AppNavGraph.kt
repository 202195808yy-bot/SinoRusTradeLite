package com.sinorus.tradelite.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueBorder
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.PageBg
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel
import com.sinorus.tradelite.ui.auth.AuthViewModel
import com.sinorus.tradelite.ui.auth.LoginScreen
import com.sinorus.tradelite.ui.chat.ChatScreen
import com.sinorus.tradelite.ui.docs.DocumentsScreen
import com.sinorus.tradelite.ui.finance.PaymentsScreen
import com.sinorus.tradelite.ui.home.HomeScreen
import com.sinorus.tradelite.ui.logistics.TrackingScreen
import com.sinorus.tradelite.ui.order.OrderCreateScreen
import com.sinorus.tradelite.ui.order.OrderDetailScreen
import com.sinorus.tradelite.ui.order.OrderListScreen
import com.sinorus.tradelite.ui.rfq.CreateRequestScreen
import com.sinorus.tradelite.ui.rfq.OfferCompareScreen
import com.sinorus.tradelite.ui.scanner.ScannerScreen
import com.sinorus.tradelite.ui.settings.SettingsAdminScreen
import com.sinorus.tradelite.ui.sync.OfflineSyncScreen

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val CREATE_RFQ = "create_rfq"
    const val COMPARE_OFFERS = "compare_offers"
    const val ORDER_CREATE = "order_create"
    const val ORDER_LIST = "order_list"
    const val ORDER_DETAIL = "order_detail"
    const val SCANNER = "scanner"
    const val DOCUMENTS = "documents"
    const val TRACKING = "tracking"
    const val PAYMENTS = "payments"
    const val CHAT = "chat"
    const val SYNC = "sync"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel,
    sharedViewModel: TradeAppViewModel
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.LOGIN
    val showBottomBar = currentRoute != Routes.LOGIN && currentRoute != Routes.SCANNER
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val uiState by sharedViewModel.uiState.collectAsState()
    val session by sharedViewModel.sessionFlow.collectAsState()
    val pendingPushNav by sharedViewModel.pendingPushNav.collectAsState()
    val inAppPopup by sharedViewModel.inAppPopup.collectAsState()
    val currentUid = session?.userId ?: -1L
    var requestedNotifPerm by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        sharedViewModel.setChatTabActive(currentRoute == Routes.CHAT)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        sharedViewModel.refreshPushStatus()
    }

    LaunchedEffect(session?.userId) {
        if (session != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !requestedNotifPerm) {
            requestedNotifPerm = true
            val granted = sharedViewModel.pushStatusFlow.value.hasPermission
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(pendingPushNav, session?.userId) {
        val link = pendingPushNav
        if (link != null && session != null) {
            val oid = link.orderId?.takeIf { it > 0L }
            if (oid != null) {
                sharedViewModel.selectOrder(oid)
                sharedViewModel.selectDocOrder(oid)
            }
            val targetRoute = when {
                link.ntype.equals("new_message", ignoreCase = true) -> {
                    sharedViewModel.openChatForOrder(oid)
                    Routes.CHAT
                }
                oid != null -> Routes.ORDER_DETAIL
                link.ntype.equals("info", ignoreCase = true) -> Routes.CHAT
                else -> Routes.HOME
            }
            if (currentRoute != targetRoute) {
                navController.navigate(targetRoute) {
                    popUpTo(Routes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
            sharedViewModel.consumePendingPushNav()
        }
    }
    val msgCount = if (currentUid <= 0L) {
        0
    } else {
        uiState.threads.sumOf { t ->
            val watermark = uiState.readWatermarks[t.id] ?: 0L
            t.messages.count { it.sender != currentUid && it.id > watermark }
        }
    }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = BrandBlue,
        selectedTextColor = BrandBlue,
        indicatorColor = BrandBlueSoft,
        unselectedIconColor = TextMuted,
        unselectedTextColor = TextMuted
    )

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = PageBg,
        bottomBar = {
            if (showBottomBar && !imeVisible) {
                val navigateTab: (String) -> Unit = { target ->
                    if (currentRoute != target) {
                        if (target == Routes.HOME) {
                            val popped = navController.popBackStack(Routes.HOME, inclusive = false)
                            if (!popped) {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            navController.navigate(target) {
                                popUpTo(Routes.HOME) {
                                    inclusive = false
                                    saveState = false
                                }
                                launchSingleTop = true
                                restoreState = false
                            }
                        }
                    }
                }
                Surface(color = CardWhite, shadowElevation = 8.dp) {
                    Column {
                        HorizontalDivider(color = CardBorder, thickness = 1.dp)
                        NavigationBar(containerColor = CardWhite, tonalElevation = 0.dp) {
                            NavigationBarItem(
                                selected = currentRoute == Routes.HOME,
                                onClick = { navigateTab(Routes.HOME) },
                                icon = { Icon(Icons.Outlined.CheckBox, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_tasks), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                colors = navItemColors
                            )
                            NavigationBarItem(
                                selected = currentRoute in setOf(
                                    Routes.ORDER_LIST, Routes.ORDER_DETAIL, Routes.COMPARE_OFFERS,
                                    Routes.ORDER_CREATE, Routes.CREATE_RFQ,
                                    Routes.TRACKING, Routes.DOCUMENTS, Routes.PAYMENTS
                                ),
                                onClick = { navigateTab(Routes.ORDER_LIST) },
                                icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_orders), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                colors = navItemColors
                            )
                            NavigationBarItem(
                                selected = currentRoute == Routes.CHAT,
                                onClick = {
                                    sharedViewModel.clearPendingChatOrder()
                                    navigateTab(Routes.CHAT)
                                },
                                icon = {
                                    BadgedBox(badge = {
                                        if (msgCount > 0) {
                                            Badge(containerColor = StatusRed, contentColor = Color.White) {
                                                Text(if (msgCount > 99) "99+" else "$msgCount")
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                                    }
                                },
                                label = { Text(stringResource(R.string.nav_chat), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                colors = navItemColors
                            )
                            NavigationBarItem(
                                selected = currentRoute in setOf(Routes.SETTINGS, Routes.SYNC),
                                onClick = { navigateTab(Routes.SETTINGS) },
                                icon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_more), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                colors = navItemColors
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val initialStart = remember {
            if (sharedViewModel.sessionFlow.value != null) Routes.HOME else Routes.LOGIN
        }
        NavHost(
            navController = navController,
            startDestination = initialStart,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Routes.LOGIN) {
                ScreenSurface {
                    LoginScreen(
                        viewModel = authViewModel,
                        onLoginSuccess = {
                            sharedViewModel.refreshAll()
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
            composable(Routes.HOME) {
                ScreenSurface {
                    HomeScreen(viewModel = sharedViewModel, onNavigate = { navController.navigate(it) })
                }
            }
            composable(Routes.CREATE_RFQ) {
                ScreenSurface {
                    CreateRequestScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onNext = { navController.navigate(Routes.COMPARE_OFFERS) }
                    )
                }
            }
            composable(Routes.COMPARE_OFFERS) {
                ScreenSurface {
                    OfferCompareScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onConfirmOffer = { navController.navigate(Routes.ORDER_CREATE) }
                    )
                }
            }
            composable(Routes.ORDER_CREATE) {
                ScreenSurface {
                    OrderCreateScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onSubmitted = {
                            navController.navigate(Routes.ORDER_DETAIL) {
                                popUpTo(Routes.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
            composable(Routes.ORDER_LIST) {
                ScreenSurface {
                    OrderListScreen(
                        viewModel = sharedViewModel,
                        onOpenOrderDetail = { navController.navigate(Routes.ORDER_DETAIL) }
                    )
                }
            }
            composable(Routes.ORDER_DETAIL) {
                ScreenSurface {
                    OrderDetailScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigate = { navController.navigate(it) }
                    )
                }
            }
            composable(Routes.SCANNER) {
                ScreenSurface {
                    ScannerScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onBound = { navController.popBackStack() },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                    )
                }
            }
            composable(Routes.DOCUMENTS) {
                ScreenSurface {
                    DocumentsScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                    )
                }
            }
            composable(Routes.TRACKING) {
                ScreenSurface { TrackingScreen(viewModel = sharedViewModel, onBack = { navController.popBackStack() }) }
            }
            composable(Routes.PAYMENTS) {
                ScreenSurface {
                    PaymentsScreen(
                        viewModel = sharedViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenOrderDocs = { orderId ->
                            sharedViewModel.selectDocOrder(orderId)
                            navController.navigate(Routes.DOCUMENTS) { launchSingleTop = true }
                        }
                    )
                }
            }
            composable(Routes.CHAT) {
                ScreenSurface {
                    ChatScreen(
                        viewModel = sharedViewModel,
                        onOpenOrder = { orderId ->
                            sharedViewModel.selectOrder(orderId)
                            navController.navigate(Routes.ORDER_DETAIL) { launchSingleTop = true }
                        },
                        onOpenDocs = { orderId ->
                            sharedViewModel.selectDocOrder(orderId)
                            navController.navigate(Routes.DOCUMENTS) { launchSingleTop = true }
                        }
                    )
                }
            }
            composable(Routes.SYNC) {
                ScreenSurface { OfflineSyncScreen(viewModel = sharedViewModel, onBack = { navController.popBackStack() }) }
            }
            composable(Routes.SETTINGS) {
                ScreenSurface {
                    SettingsAdminScreen(
                        viewModel = sharedViewModel,
                        onOpenSync = { navController.navigate(Routes.SYNC) },
                        onQuickSwitchAccount = { email ->
                            authViewModel.login(email, "TradeLite2026!") {
                                sharedViewModel.onAccountSwitched()
                                val popped = navController.popBackStack(Routes.HOME, inclusive = false)
                                if (!popped) {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },
                        onLogout = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }

    // Floating in-app heads-up notification banner (works reliably on HyperOS/MIUI even in foreground)
    AnimatedVisibility(
        visible = inAppPopup != null && showBottomBar,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val popup = inAppPopup
        if (popup != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BrandBlueBorder),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        sharedViewModel.dismissInAppPopup()
                        sharedViewModel.onPushNotificationOpened(popup.orderId, popup.ntype)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(BrandBlueSoft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (popup.ntype.equals("new_message", ignoreCase = true)) {
                                Icons.Outlined.ChatBubbleOutline
                            } else {
                                Icons.Outlined.NotificationsActive
                            },
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = popup.title,
                            color = TextMain,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = popup.body,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { sharedViewModel.dismissInAppPopup() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ScreenSurface(
    color: Color = PageBg,
    content: @Composable () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = color, content = content)
}

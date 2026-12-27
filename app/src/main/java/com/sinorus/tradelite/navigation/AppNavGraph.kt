package com.sinorus.tradelite.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.PageBg
import com.sinorus.tradelite.core.designsystem.StatusRed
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
    val currentUid = session?.userId ?: -1L
    val incomingMsgCount = uiState.threads.sumOf { t ->
        t.messages.count { currentUid <= 0L || it.sender != currentUid }
    }
    var seenIncomingCount by remember(currentUid) { mutableIntStateOf(0) }
    LaunchedEffect(currentRoute, incomingMsgCount) {
        if (currentRoute == Routes.CHAT) {
            seenIncomingCount = incomingMsgCount
        }
    }
    val msgCount = if (currentRoute == Routes.CHAT) 0 else (incomingMsgCount - seenIncomingCount).coerceAtLeast(0)

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = BrandBlue,
        selectedTextColor = BrandBlue,
        indicatorColor = BrandBlueSoft,
        unselectedIconColor = TextMuted,
        unselectedTextColor = TextMuted
    )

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
                                onClick = { navigateTab(Routes.CHAT) },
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
        NavHost(
            navController = navController,
            startDestination = Routes.LOGIN,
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
                ScreenSurface { ChatScreen(viewModel = sharedViewModel) }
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
}

@Composable
private fun ScreenSurface(
    color: Color = PageBg,
    content: @Composable () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = color, content = content)
}

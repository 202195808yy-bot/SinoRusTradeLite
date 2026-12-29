package com.sinorus.tradelite.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.formatQtyDisplay
import com.sinorus.tradelite.core.localizeIncidentText
import com.sinorus.tradelite.core.localizePersonName
import com.sinorus.tradelite.core.localizedRole
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.OfflineBanner
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.network.DealEventDto
import com.sinorus.tradelite.navigation.Routes
import com.sinorus.tradelite.ui.TradeAppViewModel
import com.sinorus.tradelite.ui.order.formatOrderAmount

private data class HomeTaskItem(
    val dealNo: String,
    val ucCode: String,
    val category: String,
    val timeLabel: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val deadlineKey: String = "9999-12-31",
    val onOpen: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: TradeAppViewModel,
    onNavigate: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val syncQueue by viewModel.syncQueueFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val pendingSyncCount = syncQueue.count { it.status == "pending" }
    var showAllEvents by remember { mutableStateOf(false) }
    var showAllTasks by remember { mutableStateOf(false) }
    var taskFilter by remember { mutableStateOf("all") }

    LaunchedEffect(Unit) {
        viewModel.refreshIfNeeded()
    }

    val roleCode = session?.roleCode ?: "buyer"
    val canCommercial = roleCode in setOf("buyer", "supplier", "finance", "admin")

    val openRfqs = if (roleCode in setOf("buyer", "supplier", "admin")) {
        state.requests.filter { it.status != "confirmed" }
    } else emptyList()
    val activeOrders = state.orders.filter { it.status !in setOf("completed", "cancelled") }
    val pendingDocs = if (roleCode in setOf("buyer", "supplier", "logistics", "customs", "admin")) {
        state.documents.filter { it.status !in setOf("verified", "rejected") }
    } else emptyList()
    // UC-10 / FM2: Actionable payment tasks scoped by RBAC (buyer submits payment, finance confirms receipt)
    val pendingPays = when (roleCode) {
        "admin" -> state.payments.filter { it.status !in setOf("confirmed", "cancelled") }
        "buyer" -> state.payments.filter {
            it.status !in setOf("confirmed", "cancelled") &&
                (it.canSubmitPayment || it.status in setOf("pending", "partial", "disputed"))
        }
        "finance" -> state.payments.filter {
            it.status !in setOf("confirmed", "cancelled") &&
                (it.canConfirmReceipt || it.canSubmitPayment)
        }
        else -> emptyList()
    }

    // FR-009: Role-scoped tasks sorted chronologically by deadline (1:1 with KPI count)
    val rfqTag = pickByLang(currentLang, "询报价", "Запрос", "RFQ")
    val signReadyTag = pickByLang(currentLang, "待选标签约", "К подписанию", "Ready to Sign")
    val orderTag = pickByLang(currentLang, "订单履约", "Заказ", "Order")
    val docTag = pickByLang(currentLang, "报关单证", "Документ", "Customs Doc")
    val payTag = pickByLang(currentLang, "财务结算", "Оплата", "Settlement")

    fun dyn(raw: String): String =
        state.dynamicTranslations["$currentLang|${raw.trim()}"] ?: raw

    val taskDynamicInputs = remember(openRfqs, activeOrders, currentLang, session?.companyName) {
        buildList {
            openRfqs.forEach { rfq ->
                add(pickTranslatedTitle(currentLang, rfq.title, rfq.titleTranslated, rfq.number))
            }
            activeOrders.forEach { order ->
                add(pickTranslatedTitle(currentLang, order.requestTitle, order.requestTitleTranslated, order.number))
                add(pickByLang(currentLang, order.supplierCompanyCn, order.supplierCompanyRu, ""))
            }
            session?.companyName?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.filter { it.isNotBlank() }.distinct()
    }
    LaunchedEffect(taskDynamicInputs, currentLang) {
        viewModel.ensureDynamicTranslations(taskDynamicInputs, currentLang)
    }

    val tasks = buildList {
        openRfqs.forEach { rfq ->
            val isReadyToSign = roleCode == "buyer" && rfq.status == "quoted"
            val baseRfqTitle = pickTranslatedTitle(currentLang, rfq.title, rfq.titleTranslated, rfq.number)
            add(
                HomeTaskItem(
                    dealNo = rfq.number,
                    ucCode = if (isReadyToSign) signReadyTag else rfqTag,
                    category = "rfq",
                    timeLabel = rfq.deadline ?: localizedStatus(rfq.status),
                    title = dyn(baseRfqTitle),
                    subtitle = "${formatQtyDisplay(rfq.qty)} ${localizedUnit(currentLang, rfq.unit)} · ${rfq.incoterms ?: "CIF"} · ${rfq.currency}",
                    accentColor = if (isReadyToSign) StatusGreen else BrandBlue,
                    badgeBg = if (isReadyToSign) StatusGreenSoft else BrandBlueSoft,
                    badgeFg = if (isReadyToSign) StatusGreen else BrandBlue,
                    deadlineKey = rfq.deadline ?: "9999-12-30",
                    onOpen = {
                        viewModel.selectRequest(rfq.id)
                        onNavigate(Routes.COMPARE_OFFERS)
                    }
                )
            )
        }
        activeOrders.forEach { order ->
            val doneStages = order.stages.count { it.status == "completed" }
            val nextStageDeadline = order.stages
                .filter { it.status != "completed" }
                .mapNotNull { it.plannedDate }
                .minOrNull()
            val baseSupName = pickByLang(currentLang, order.supplierCompanyCn, order.supplierCompanyRu, "")
            val supName = dyn(baseSupName)
            val baseOrderTitle = pickTranslatedTitle(currentLang, order.requestTitle, order.requestTitleTranslated, order.number)
            val orderSub = if (canCommercial) "$supName · ${formatOrderAmount(order.totalAmount, order.currency)}" else supName
            add(
                HomeTaskItem(
                    dealNo = order.number,
                    ucCode = orderTag,
                    category = "order",
                    timeLabel = nextStageDeadline ?: stringResource(R.string.home_stages_progress, doneStages, order.stages.size),
                    title = dyn(baseOrderTitle),
                    subtitle = orderSub,
                    accentColor = StatusGreen,
                    badgeBg = StatusGreenSoft,
                    badgeFg = StatusGreen,
                    deadlineKey = nextStageDeadline ?: "9999-12-29",
                    onOpen = {
                        viewModel.selectOrder(order.id)
                        onNavigate(Routes.ORDER_DETAIL)
                    }
                )
            )
        }
        pendingDocs.forEach { doc ->
            add(
                HomeTaskItem(
                    dealNo = doc.orderNumber ?: "DOC #${doc.id}",
                    ucCode = docTag,
                    category = "doc",
                    timeLabel = doc.expiresAt ?: localizedStatus(doc.status),
                    title = pickByLang(currentLang, doc.typeNameCn, doc.typeNameRu, doc.typeCode ?: "DOC"),
                    subtitle = stringResource(R.string.home_expires_kb, doc.expiresAt ?: "—", doc.sizeKb),
                    accentColor = StatusAmber,
                    badgeBg = StatusAmberSoft,
                    badgeFg = StatusAmber,
                    deadlineKey = doc.expiresAt ?: "9999-12-28",
                    onOpen = {
                        viewModel.selectDocOrder(doc.order)
                        onNavigate(Routes.DOCUMENTS)
                    }
                )
            )
        }
        pendingPays.forEach { pay ->
            val methodLabel = when (pay.method.lowercase()) {
                "bank_transfer", "wire", "swift" -> pickByLang(currentLang, "银行电汇", "Банковский перевод", "Bank Transfer")
                "letter_of_credit", "lc", "l/c" -> pickByLang(currentLang, "信用证", "Аккредитив", "L/C")
                else -> pay.method
            }
            add(
                HomeTaskItem(
                    dealNo = pay.number,
                    ucCode = payTag,
                    category = "pay",
                    timeLabel = localizedStatus(pay.status),
                    title = formatOrderAmount(pay.amount, pay.currency),
                    subtitle = stringResource(R.string.home_order_method, pay.orderNumber ?: "#${pay.order}", methodLabel),
                    accentColor = StatusRed,
                    badgeBg = StatusRedSoft,
                    badgeFg = StatusRed,
                    deadlineKey = "9999-12-27",
                    onOpen = {
                        viewModel.selectPaymentOrder(pay.order)
                        onNavigate(Routes.PAYMENTS)
                    }
                )
            )
        }
    }.sortedBy { it.deadlineKey }

    PullToRefreshBox(
        isRefreshing = state.isManualRefreshing,
        onRefresh = { viewModel.refreshAll(manual = true) },
        modifier = Modifier.fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val activeOrg = state.organizations.firstOrNull { it.isActive }
            val activeCompanyLabel = if (activeOrg != null) {
                pickByLang(currentLang, activeOrg.nameCn, activeOrg.nameRu, activeOrg.nameRu)
            } else {
                val rawCompany = session?.companyName?.takeIf { it.isNotBlank() }
                if (rawCompany != null) {
                    dyn(pickByLang(currentLang, rawCompany, rawCompany, ""))
                } else {
                    stringResource(R.string.greeting_sub)
                }
            }
            val displayName = session?.fullName?.takeIf { it.isNotBlank() }?.let { localizePersonName(currentLang, it) }
                ?: stringResource(R.string.greeting_user)
            val avatarInitial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            val cleanRole = localizedRole(session?.roleCode).replace(Regex("^R\\d+\\s*"), "")
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(BrandBlueSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarInitial,
                        color = BrandBlue,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = displayName,
                        color = TextMain,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeCompanyLabel,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PillBadge(
                    text = cleanRole,
                    bg = BrandBlueSoft,
                    fg = BrandBlue
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (state.isOnline) StatusGreenSoft else StatusAmberSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(if (state.isOnline) StatusGreen else StatusAmber, CircleShape)
                        )
                        Text(
                            text = if (state.isOnline) {
                                pickByLang(currentLang, "在线", "Онлайн", "Online")
                            } else {
                                pickByLang(currentLang, "离线", "Офлайн", "Offline")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.isOnline) StatusGreen else StatusAmber
                        )
                    }
                }
            }
        }

        if (state.organizations.size > 1) {
            var orgMenuExpanded by remember { mutableStateOf(false) }
            val activeOrg = state.organizations.firstOrNull { it.isActive } ?: state.organizations.first()
            val activeOrgTitle = pickByLang(currentLang, activeOrg.nameCn, activeOrg.nameRu, activeOrg.nameRu)
            val activeRoleLabel = localizedRole(activeOrg.roleCode).replace(Regex("^R\\d+\\s*"), "")
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pickByLang(currentLang, "当前企业", "Текущая организация", "Active Organization"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = "$activeOrgTitle · $activeRoleLabel",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandBlueSoft,
                            modifier = Modifier.clickable { orgMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = pickByLang(currentLang, "切换", "Сменить", "Switch"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                DropdownMenu(
                    expanded = orgMenuExpanded,
                    onDismissRequest = { orgMenuExpanded = false }
                ) {
                    state.organizations.forEach { org ->
                        val orgTitle = pickByLang(currentLang, org.nameCn, org.nameRu, org.nameRu)
                        val roleLabel = localizedRole(org.roleCode).replace(Regex("^R\\d+\\s*"), "")
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = orgTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (org.isActive) FontWeight.Bold else FontWeight.Normal,
                                            color = if (org.isActive) BrandBlue else TextMain
                                        )
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    if (org.isActive) {
                                        PillBadge(stringResource(R.string.org_current_badge), StatusGreenSoft, StatusGreen)
                                    }
                                }
                            },
                            onClick = {
                                orgMenuExpanded = false
                                if (!org.isActive) {
                                    viewModel.switchOrganization(org.companyId)
                                }
                            }
                        )
                    }
                }
            }
        }

        if (!state.isOnline) {
            OfflineBanner(state.errorMessage ?: stringResource(R.string.offline_banner))
        }
        state.bannerMessage?.let { rawMsg ->
            val displayMsg = pickBilingualMessage(currentLang, rawMsg)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(displayMsg, color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("✕", color = StatusGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        if (state.isLoading) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrandBlueSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = BrandBlue
                        )
                        Text(
                            text = pickByLang(
                                currentLang,
                                "正在同步工作台数据...",
                                "Загрузка данных рабочего стола...",
                                "Syncing workspace data..."
                            ),
                            color = BrandBlue,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                        color = BrandBlue,
                        trackColor = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // FR-008 Compact Single-Row KPI Strip powered by live Django GET /api/v1/trade/dashboard/
        val alertTotal = state.dashboard.expiringDocs + state.dashboard.overdueTasks
        val formattedPay = formatCompactCny(state.dashboard.pendingPayments, currentLang)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KpiStripCell(
                    value = "${tasks.size}",
                    label = pickByLang(currentLang, "待处理", "Задачи", "Tasks"),
                    valueColor = if (tasks.size > 0) StatusRed else TextMain,
                    modifier = Modifier.weight(1f),
                    onClick = { tasks.firstOrNull()?.onOpen?.invoke() ?: onNavigate(Routes.ORDER_DETAIL) }
                )
                KpiStripDivider()
                KpiStripCell(
                    value = "${state.dashboard.activeOrders}",
                    label = pickByLang(currentLang, "进行中", "Заказы", "Active"),
                    valueColor = BrandBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.ORDER_DETAIL) }
                )
                if (canCommercial) {
                    KpiStripDivider()
                    KpiStripCell(
                        value = formattedPay,
                        label = pickByLang(currentLang, "待付款", "К оплате", "Payable"),
                        valueColor = TextMain,
                        valueFontSize = 15.sp,
                        modifier = Modifier.weight(1.25f),
                        onClick = {
                            viewModel.selectPaymentOrder(null)
                            onNavigate(Routes.PAYMENTS)
                        }
                    )
                }
                KpiStripDivider()
                KpiStripCell(
                    value = "$alertTotal",
                    label = pickByLang(currentLang, "预警", "Риски", "Alerts"),
                    valueColor = if (alertTotal > 0) StatusAmber else TextMuted,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.DOCUMENTS) }
                )
            }
        }

        // FR-010: Role-aware equal-width Quick Action Tile Bar (no horizontal clipping)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (roleCode in setOf("supplier", "logistics", "customs")) {
                    QuickActionTile(
                        icon = Icons.Outlined.QrCodeScanner,
                        label = pickByLang(currentLang, "扫码", "Сканер", "Scan"),
                        iconBg = BrandBlueSoft,
                        iconTint = BrandBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.SCANNER) }
                    )
                }
                if (roleCode == "buyer") {
                    QuickActionTile(
                        icon = Icons.Outlined.AddCircleOutline,
                        label = pickByLang(currentLang, "发起询价", "Запрос", "New RFQ"),
                        iconBg = BrandBlueSoft,
                        iconTint = BrandBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.CREATE_RFQ) }
                    )
                }
                if (roleCode in setOf("buyer", "supplier", "logistics", "customs")) {
                    QuickActionTile(
                        icon = Icons.Outlined.Description,
                        label = pickByLang(currentLang, "单证", "Документы", "Docs"),
                        iconBg = Color(0xFFF1F5F9),
                        iconTint = TextMain,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.DOCUMENTS) }
                    )
                }
                if (roleCode in setOf("buyer", "supplier", "logistics", "customs", "finance")) {
                    QuickActionTile(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        label = pickByLang(currentLang, "消息", "Чат", "Chat"),
                        iconBg = BrandBlueSoft,
                        iconTint = BrandBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.CHAT) }
                    )
                }
                QuickActionTile(
                    icon = Icons.Outlined.CloudSync,
                    label = pickByLang(currentLang, "离线同步", "Синхр.", "Sync"),
                    iconBg = StatusGreenSoft,
                    iconTint = StatusGreen,
                    badgeCount = pendingSyncCount,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Routes.SYNC) }
                )
            }
        }

        Text(
            text = pickByLang(currentLang, "待办任务 (${tasks.size})", "Задачи (${tasks.size})", "Tasks (${tasks.size})"),
            color = TextMain,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        val rfqChipLabel = pickByLang(currentLang, "询价", "RFQ", "RFQ")
        val orderChipLabel = pickByLang(currentLang, "订单", "Заказы", "Orders")
        val docChipLabel = pickByLang(currentLang, "单证", "Док.", "Docs")
        val payChipLabel = pickByLang(currentLang, "结算", "Оплата", "Pay")
        val taskCategories = listOf(
            "all" to pickByLang(currentLang, "全部 (${tasks.size})", "Все (${tasks.size})", "All (${tasks.size})"),
            "rfq" to "$rfqChipLabel (${tasks.count { it.category == "rfq" }})",
            "order" to "$orderChipLabel (${tasks.count { it.category == "order" }})",
            "doc" to "$docChipLabel (${tasks.count { it.category == "doc" }})",
            "pay" to "$payChipLabel (${tasks.count { it.category == "pay" }})"
        ).filter { (key, _) -> key == "all" || tasks.any { it.category == key } }

        val effectiveFilter = if (taskCategories.any { it.first == taskFilter }) taskFilter else "all"

        if (taskCategories.size > 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                taskCategories.forEach { (key, label) ->
                    val selected = effectiveFilter == key
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) BrandBlue else CardWhite,
                        border = if (selected) null else BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                taskFilter = key
                                showAllTasks = false
                            }
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else TextMuted,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        val filteredTasks = if (effectiveFilter == "all") tasks else tasks.filter { it.category == effectiveFilter }
        val visibleTasks = if (showAllTasks) filteredTasks else filteredTasks.take(5)

        if (visibleTasks.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                if (state.isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = BrandBlue
                        )
                        Text(
                            text = pickByLang(
                                currentLang,
                                "正在加载待办任务...",
                                "Загрузка задач...",
                                "Loading tasks..."
                            ),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TaskAlt,
                            contentDescription = null,
                            tint = StatusGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = pickByLang(
                                currentLang,
                                "当前暂无待办任务",
                                "Нет активных задач",
                                "All caught up — no pending tasks"
                            ),
                            color = TextMain,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        visibleTasks.forEach { task ->
            Card(
                onClick = { task.onOpen() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(task.accentColor))
                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = task.dealNo,
                                    color = TextMain,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PillBadge(task.ucCode, task.badgeBg, task.badgeFg)
                            }
                            PillBadge(task.timeLabel, task.badgeBg, task.badgeFg)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = task.title,
                                    color = TextMain,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = task.subtitle,
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredTasks.size > 5) {
            Surface(
                onClick = { showAllTasks = !showAllTasks },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showAllTasks) {
                            pickByLang(currentLang, "收起列表 ▴", "Свернуть ▴", "Collapse ▴")
                        } else {
                            pickByLang(
                                currentLang,
                                "展开全部 (还有 ${filteredTasks.size - 5} 条) ▾",
                                "Показать все (ещё ${filteredTasks.size - 5}) ▾",
                                "Show all (${filteredTasks.size - 5} more) ▾"
                            )
                        },
                        color = BrandBlue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        // FR-011: Chronological Deal Event Feed (actor + timestamp)
        Text(
            text = stringResource(R.string.home_event_feed_title),
            color = TextMain,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        val existingEventNumbers = state.dashboard.recentEvents.map { it.orderNumber }.toSet()
        val syntheticRfqEvents = openRfqs
            .filter { it.number.isNotBlank() && it.number !in existingEventNumbers }
            .map { req ->
                val zhTitle = pickTranslatedTitle("zh", req.title, req.titleTranslated, req.number)
                val ruTitle = pickTranslatedTitle("ru", req.title, req.titleTranslated, req.number)
                val enTitle = pickTranslatedTitle("en", req.title, req.titleTranslated, req.number)
                DealEventDto(
                    eventType = "rfq",
                    orderId = req.id,
                    orderNumber = req.number,
                    titleZh = "发起询价单「$zhTitle」",
                    titleRu = "Создан запрос цены «$ruTitle»",
                    titleEn = "RFQ created: $enTitle",
                    actorName = session?.fullName?.takeIf { it.isNotBlank() } ?: "Покупатель / 采购商",
                    timestamp = req.createdAt.orEmpty()
                )
            }
        val mergedEvents = (syntheticRfqEvents + state.dashboard.recentEvents)
            .sortedByDescending { it.timestamp }
            .distinctBy { "${it.eventType}|${it.orderNumber}|${it.titleZh}|${formatShortEventTime(it.timestamp)}" }
            .take(10)

        if (mergedEvents.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                if (state.isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = BrandBlue
                        )
                        Text(
                            text = pickByLang(
                                currentLang,
                                "正在加载交易动态...",
                                "Загрузка событий...",
                                "Loading deal events..."
                            ),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.home_event_empty),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            val allEvents = mergedEvents
            val eventTitles = remember(allEvents, currentLang) {
                allEvents.map { ev ->
                    val rawTitle = pickByLang(currentLang, ev.titleZh, ev.titleRu, ev.titleEn)
                    humanizeFeedTitle(rawTitle, currentLang)
                }
            }
            LaunchedEffect(eventTitles, currentLang) {
                viewModel.ensureDynamicTranslations(eventTitles, currentLang)
            }
            val visibleEvents = if (showAllEvents) allEvents else allEvents.take(3)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    visibleEvents.forEachIndexed { idx, ev ->
                        val isLast = idx == visibleEvents.lastIndex
                        val baseTitle = eventTitles.getOrElse(idx) {
                            humanizeFeedTitle(pickByLang(currentLang, ev.titleZh, ev.titleRu, ev.titleEn), currentLang)
                        }
                        val evTitle = state.dynamicTranslations["$currentLang|${baseTitle.trim()}"] ?: baseTitle
                        val shortTs = formatShortEventTime(ev.timestamp)
                        val actorLabel = localizePersonName(currentLang, ev.actorName)
                        val dotColor = when (ev.eventType.lowercase()) {
                            "rfq" -> Color(0xFF6366F1)
                            "incident" -> StatusRed
                            "payment" -> StatusAmber
                            "stage" -> StatusGreen
                            "document", "tracking" -> BrandBlue
                            else -> TextMuted
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clickable {
                                    if (ev.eventType.equals("rfq", ignoreCase = true)) {
                                        viewModel.selectRequest(ev.orderId)
                                        onNavigate(Routes.COMPARE_OFFERS)
                                    } else {
                                        viewModel.selectOrder(ev.orderId)
                                        onNavigate(Routes.ORDER_DETAIL)
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(16.dp)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(dotColor, CircleShape)
                                )
                                if (!isLast) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .width(1.5.dp)
                                            .weight(1f)
                                            .background(CardBorder)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp, bottom = if (isLast) 0.dp else 10.dp)
                            ) {
                                Text(
                                    text = evTitle,
                                    color = TextMain,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${ev.orderNumber} · $actorLabel · $shortTs",
                                    color = TextMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!isLast) {
                                    HorizontalDivider(
                                        color = CardBorder.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (allEvents.size > 3) {
                        HorizontalDivider(
                            color = CardBorder.copy(alpha = 0.55f),
                            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAllEvents = !showAllEvents }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val toggleLabel = if (showAllEvents) {
                                pickByLang(currentLang, "收起", "Свернуть", "Collapse")
                            } else {
                                pickByLang(
                                    currentLang,
                                    "展开全部 (${allEvents.size})",
                                    "Показать все (${allEvents.size})",
                                    "Show all (${allEvents.size})"
                                )
                            }
                            Text(
                                text = toggleLabel,
                                color = BrandBlue,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    }
}

@Composable
private fun KpiStripCell(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    valueFontSize: androidx.compose.ui.unit.TextUnit = 18.sp,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = valueFontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            color = TextMuted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KpiStripDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(CardBorder)
    )
}

private fun formatCompactCny(raw: String?, lang: String): String {
    val numeric = raw?.replace(",", "")?.replace(" ", "")?.trim()?.toDoubleOrNull() ?: 0.0
    if (numeric <= 0.0) return "¥0"
    return when {
        numeric >= 1_000_000.0 && lang == "zh" -> String.format(Locale.US, "¥%.1f万", numeric / 10_000.0)
        numeric >= 1_000_000.0 -> String.format(Locale.US, "¥%.1fM", numeric / 1_000_000.0)
        else -> "¥" + NumberFormat.getIntegerInstance(Locale.US).format(numeric.toLong())
    }
}

private fun formatShortEventTime(raw: String): String {
    val normalized = raw.replace("T", " ").trim()
    return if (normalized.length >= 16 && normalized[4] == '-') {
        normalized.substring(5, 16)
    } else {
        normalized.take(16)
    }
}

private fun humanizeFeedTitle(rawTitle: String, lang: String): String {
    if (rawTitle.contains("влагозащитная обмотка")) {
        return when {
            lang.startsWith("zh", ignoreCase = true) -> "异常事件（包装核查）：后贝加尔斯克口岸过境前需对 3 号托盘增加防潮缠膜加固"
            lang.startsWith("en", ignoreCase = true) -> "Incident (Packaging): Moisture-proof wrap needed for Pallet #3 before Zabaikalsk transit"
            else -> rawTitle
        }
    }
    if (rawTitle.contains("EAN/QR:") || (rawTitle.contains("fn=") && rawTitle.contains("s="))) {
        val batch = Regex("PL-\\d{4}-\\d+").find(rawTitle)?.value
        val amt = Regex("s=([0-9]+(?:\\.[0-9]+)?)").find(rawTitle)?.groupValues?.getOrNull(1)
        return if (amt != null) {
            when (lang) {
                "ru" -> if (batch != null) "Партия $batch: привязан чек по QR ($amt)" else "Привязан чек по QR ($amt)"
                "en" -> if (batch != null) "Batch $batch: receipt QR bound ($amt)" else "Receipt QR bound ($amt)"
                else -> if (batch != null) "批次 $batch 扫码登记票据凭证（金额 $amt）" else "扫码登记票据凭证（金额 $amt）"
            }
        } else {
            when (lang) {
                "ru" -> if (batch != null) "Партия $batch: выполнено сканирование" else "Выполнено сканирование партии"
                "en" -> if (batch != null) "Batch $batch: scan verified" else "Batch scan verified"
                else -> if (batch != null) "批次 $batch 完成扫码核验" else "已完成批次扫码核验"
            }
        }
    }
    if (rawTitle.endsWith(" submitted")) {
        val statusWord = when {
            lang.startsWith("zh", ignoreCase = true) -> "已提交待核销"
            lang.startsWith("ru", ignoreCase = true) -> "Оплата отправлена"
            else -> "payment submitted"
        }
        return localizeIncidentText(lang, rawTitle.removeSuffix("submitted") + statusWord)
    }
    return localizeIncidentText(lang, rawTitle)
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBg, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(StatusAmber, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = label,
            color = TextMain,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

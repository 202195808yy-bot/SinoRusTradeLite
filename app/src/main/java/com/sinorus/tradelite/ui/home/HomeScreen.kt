package com.sinorus.tradelite.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.sinorus.tradelite.core.localizedRole
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueBorder
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.OfflineBanner
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedBorder
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.navigation.Routes
import com.sinorus.tradelite.ui.TradeAppViewModel

private data class HomeTaskItem(
    val dealNo: String,
    val ucCode: String,
    val timeLabel: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val deadlineKey: String = "9999-12-31",
    val onOpen: () -> Unit
)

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

    LaunchedEffect(Unit) {
        viewModel.refreshAll()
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
    val pendingPays = if (canCommercial) {
        state.payments.filter { it.status !in setOf("confirmed", "cancelled") }
    } else emptyList()

    // FR-009: Role-scoped today's tasks sorted chronologically by deadline (1:1 with KPI count)
    val tasks = buildList {
        openRfqs.forEach { rfq ->
            add(
                HomeTaskItem(
                    dealNo = rfq.number,
                    ucCode = "UC-04",
                    timeLabel = rfq.deadline ?: localizedStatus(rfq.status),
                    title = pickTranslatedTitle(currentLang, rfq.title, rfq.titleTranslated, rfq.number),
                    subtitle = "${rfq.qty} ${rfq.unit} · ${rfq.incoterms ?: "CIF"} · ${rfq.currency}",
                    accentColor = BrandBlue,
                    badgeBg = BrandBlueSoft,
                    badgeFg = BrandBlue,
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
            val supName = pickByLang(currentLang, order.supplierCompanyCn, order.supplierCompanyRu, "")
            val orderSub = if (canCommercial) "$supName · ${order.totalAmount} ${order.currency}" else supName
            add(
                HomeTaskItem(
                    dealNo = order.number,
                    ucCode = "UC-05",
                    timeLabel = nextStageDeadline ?: stringResource(R.string.home_stages_progress, doneStages, order.stages.size),
                    title = pickTranslatedTitle(currentLang, order.requestTitle, order.requestTitleTranslated, order.number),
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
                    ucCode = "UC-08",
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
            add(
                HomeTaskItem(
                    dealNo = pay.number,
                    ucCode = "UC-10",
                    timeLabel = localizedStatus(pay.status),
                    title = "${pay.amount} ${pay.currency}",
                    subtitle = stringResource(R.string.home_order_method, pay.orderNumber ?: "#${pay.order}", pay.method),
                    accentColor = StatusRed,
                    badgeBg = StatusRedSoft,
                    badgeFg = StatusRed,
                    deadlineKey = "9999-12-27",
                    onOpen = { onNavigate(Routes.PAYMENTS) }
                )
            )
        }
    }.sortedBy { it.deadlineKey }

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
                session?.companyName ?: stringResource(R.string.greeting_sub)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.greeting_prefix), color = BrandBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(session?.fullName ?: stringResource(R.string.greeting_user), color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(activeCompanyLabel, color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.refreshAll() }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh", tint = BrandBlue)
                }
                PillBadge(
                    text = localizedRole(session?.roleCode),
                    bg = BrandBlueSoft,
                    fg = BrandBlue
                )
            }
        }

        if (state.organizations.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.organizations.forEach { org ->
                    val orgTitle = pickByLang(currentLang, org.nameCn, org.nameRu, org.nameRu)
                    val roleLabel = localizedRole(org.roleCode)
                    FilterChip(
                        selected = org.isActive,
                        onClick = {
                            if (!org.isActive) {
                                viewModel.switchOrganization(org.companyId)
                            }
                        },
                        label = {
                            Text(
                                text = "$orgTitle · $roleLabel",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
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

        // Dual KPI Cards powered by live Django GET /api/v1/trade/dashboard/
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StatusRedSoft),
                border = BorderStroke(1.dp, StatusRedBorder)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${tasks.size}", color = StatusRed, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.size(28.dp).background(StatusAmberSoft, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.PriorityHigh, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(stringResource(R.string.kpi_attention_title), color = StatusRed, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.home_kpi_rfq_stages, openRfqs.size, state.dashboard.pendingStages), color = TextMuted, style = MaterialTheme.typography.labelSmall)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BrandBlueSoft),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${state.dashboard.activeOrders}", color = BrandBlue, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.size(28.dp).background(Color(0xFFDBEAFE), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(stringResource(R.string.kpi_active_title), color = BrandBlue, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.home_sync_pending, pendingSyncCount), color = TextMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // FR-008 Second KPI Row: Equal-height Pending Payment Amount (commercial roles) & Expiring/Overdue Alerts
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (canCommercial) {
                val pendingPayLabel = state.dashboard.pendingPayments ?: "0"
                Card(
                    onClick = { onNavigate(Routes.PAYMENTS) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(pendingPayLabel, color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.kpi_pending_pay_title), color = BrandBlue, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.kpi_pending_pay_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Card(
                onClick = { onNavigate(Routes.DOCUMENTS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = StatusAmberSoft),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${state.dashboard.overdueTasks}", color = StatusAmber, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.kpi_expiring_overdue_title), color = TextMain, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                    Text(
                        stringResource(R.string.kpi_expiring_overdue_sub, state.dashboard.expiringDocs, state.dashboard.overdueTasks),
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // FR-010: Role-aware Quick Actions (Scan, Create RFQ, Upload Docs, Send Message, Sync Queue)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (roleCode in setOf("supplier", "logistics", "customs")) {
                QuickActionPill(stringResource(R.string.chip_scan), BrandBlueSoft, BrandBlue) { onNavigate(Routes.SCANNER) }
            }
            if (roleCode == "buyer") {
                QuickActionPill(stringResource(R.string.chip_rfq), CardWhite, TextMain, CardBorder) { onNavigate(Routes.CREATE_RFQ) }
            }
            if (roleCode in setOf("buyer", "supplier", "logistics", "customs")) {
                QuickActionPill(stringResource(R.string.chip_docs), CardWhite, TextMain, CardBorder) { onNavigate(Routes.DOCUMENTS) }
            }
            if (roleCode in setOf("buyer", "supplier", "logistics", "customs", "finance")) {
                QuickActionPill(stringResource(R.string.chip_message), BrandBlueSoft, BrandBlue) { onNavigate(Routes.CHAT) }
            }
            QuickActionPill("${stringResource(R.string.chip_sync)} ($pendingSyncCount)", StatusGreenSoft, StatusGreen) { onNavigate(Routes.SYNC) }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.today_tasks), color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = stringResource(if (state.isOnline) R.string.home_api_live else R.string.home_offline),
                color = if (state.isOnline) StatusGreen else StatusAmber,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        tasks.forEach { task ->
            Card(
                onClick = { task.onOpen() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(task.accentColor))
                    Column(modifier = Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(task.dealNo, color = TextMain, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                PillBadge(task.ucCode, BrandBlueSoft, BrandBlue)
                            }
                            PillBadge(task.timeLabel, task.badgeBg, task.badgeFg)
                        }
                        Text(task.title, color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(task.subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.task_cta), color = BrandBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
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
        if (state.dashboard.recentEvents.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text(
                    text = stringResource(R.string.home_event_empty),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.dashboard.recentEvents.take(6).forEach { ev ->
                        val evTitle = pickByLang(currentLang, ev.titleZh, ev.titleRu, ev.titleEn)
                        val shortTs = ev.timestamp.replace("T", " ").take(16)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectOrder(ev.orderId)
                                    onNavigate(Routes.ORDER_DETAIL)
                                },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ev.orderNumber, color = BrandBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(shortTs, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(evTitle, color = TextMain, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(
                                stringResource(R.string.home_event_actor, pickBilingualMessage(currentLang, ev.actorName)),
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    bg: Color,
    fg: Color,
    border: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = border?.let { BorderStroke(1.dp, it) },
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

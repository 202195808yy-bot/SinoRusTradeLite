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
import com.sinorus.tradelite.core.pickByLang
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
    val route: String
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

    val openRfq = state.requests.firstOrNull { it.status != "confirmed" }
    val firstOrder = state.orders.firstOrNull()
    val pendingDoc = state.documents.firstOrNull { it.status != "verified" }
    val pendingPay = state.payments.firstOrNull { it.status != "confirmed" }

    val tasks = buildList {
        if (openRfq != null) {
            add(
                HomeTaskItem(
                    dealNo = openRfq.number,
                    ucCode = "UC-04",
                    timeLabel = stringResource(R.string.home_offers_count, state.offers.size),
                    title = openRfq.title,
                    subtitle = "${openRfq.qty} ${openRfq.unit} · ${openRfq.incoterms ?: "CIF"} · ${openRfq.currency}",
                    accentColor = BrandBlue,
                    badgeBg = BrandBlueSoft,
                    badgeFg = BrandBlue,
                    route = Routes.COMPARE_OFFERS
                )
            )
        }
        if (firstOrder != null) {
            val doneStages = firstOrder.stages.count { it.status == "completed" }
            val supName = pickByLang(currentLang, firstOrder.supplierCompanyCn, firstOrder.supplierCompanyRu, "")
            add(
                HomeTaskItem(
                    dealNo = firstOrder.number,
                    ucCode = "UC-05",
                    timeLabel = stringResource(R.string.home_stages_progress, doneStages, firstOrder.stages.size),
                    title = firstOrder.requestTitle ?: firstOrder.number,
                    subtitle = "$supName · ${firstOrder.totalAmount} ${firstOrder.currency}",
                    accentColor = StatusGreen,
                    badgeBg = StatusGreenSoft,
                    badgeFg = StatusGreen,
                    route = Routes.ORDER_DETAIL
                )
            )
        }
        if (pendingDoc != null) {
            add(
                HomeTaskItem(
                    dealNo = pendingDoc.orderNumber ?: "DOC #${pendingDoc.id}",
                    ucCode = "UC-08",
                    timeLabel = localizedStatus(pendingDoc.status),
                    title = pickByLang(currentLang, pendingDoc.typeNameCn, pendingDoc.typeNameRu, pendingDoc.typeCode ?: "DOC"),
                    subtitle = stringResource(R.string.home_expires_kb, pendingDoc.expiresAt ?: "—", pendingDoc.sizeKb),
                    accentColor = StatusAmber,
                    badgeBg = StatusAmberSoft,
                    badgeFg = StatusAmber,
                    route = Routes.DOCUMENTS
                )
            )
        }
        if (pendingPay != null) {
            add(
                HomeTaskItem(
                    dealNo = pendingPay.number,
                    ucCode = "UC-10",
                    timeLabel = localizedStatus(pendingPay.status),
                    title = "${pendingPay.amount} ${pendingPay.currency}",
                    subtitle = stringResource(R.string.home_order_method, pendingPay.orderNumber ?: "#${pendingPay.order}", pendingPay.method),
                    accentColor = StatusRed,
                    badgeBg = StatusRedSoft,
                    badgeFg = StatusRed,
                    route = Routes.PAYMENTS
                )
            )
        }
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.greeting_prefix), color = BrandBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(session?.fullName ?: stringResource(R.string.greeting_user), color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(session?.companyName ?: stringResource(R.string.greeting_sub), color = TextMuted, style = MaterialTheme.typography.bodySmall)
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
        state.bannerMessage?.let { msg ->
            Surface(shape = RoundedCornerShape(10.dp), color = StatusGreenSoft, modifier = Modifier.fillMaxWidth()) {
                Text(msg, color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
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
                        Text("${state.dashboard.attentionRequired}", color = StatusRed, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.size(28.dp).background(StatusAmberSoft, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.PriorityHigh, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(stringResource(R.string.kpi_attention_title), color = StatusRed, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.home_kpi_rfq_stages, state.dashboard.openRequests, state.dashboard.pendingStages), color = TextMuted, style = MaterialTheme.typography.labelSmall)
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

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionPill(stringResource(R.string.chip_scan), BrandBlueSoft, BrandBlue) { onNavigate(Routes.SCANNER) }
            QuickActionPill(stringResource(R.string.chip_rfq), CardWhite, TextMain, CardBorder) { onNavigate(Routes.CREATE_RFQ) }
            QuickActionPill(stringResource(R.string.chip_docs), CardWhite, TextMain, CardBorder) { onNavigate(Routes.DOCUMENTS) }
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
                onClick = { onNavigate(task.route) },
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

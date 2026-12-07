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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueBorder
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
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

/**
 * High-fidelity Home Screen matching Figure 15 of the course design specification.
 */
@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val tasks = listOf(
        HomeTaskItem(
            dealNo = "TR-2026-0418", ucCode = "UC-04", timeLabel = stringResource(R.string.task_1_time),
            title = stringResource(R.string.task_1_title), subtitle = stringResource(R.string.task_1_sub),
            accentColor = BrandBlue, badgeBg = BrandBlueSoft, badgeFg = BrandBlue,
            route = Routes.COMPARE_OFFERS
        ),
        HomeTaskItem(
            dealNo = "TR-2026-0402", ucCode = "UC-05", timeLabel = stringResource(R.string.task_2_time),
            title = stringResource(R.string.task_2_title), subtitle = stringResource(R.string.task_2_sub),
            accentColor = StatusGreen, badgeBg = StatusGreenSoft, badgeFg = StatusGreen,
            route = Routes.ORDER_DETAIL
        ),
        HomeTaskItem(
            dealNo = "TR-2026-0397", ucCode = "UC-08", timeLabel = stringResource(R.string.task_3_time),
            title = stringResource(R.string.task_3_title), subtitle = stringResource(R.string.task_3_sub),
            accentColor = StatusAmber, badgeBg = StatusAmberSoft, badgeFg = StatusAmber,
            route = Routes.DOCUMENTS
        ),
        HomeTaskItem(
            dealNo = "TR-2026-0391", ucCode = "UC-10", timeLabel = stringResource(R.string.task_4_time),
            title = stringResource(R.string.task_4_title), subtitle = stringResource(R.string.task_4_sub),
            accentColor = StatusRed, badgeBg = StatusRedSoft, badgeFg = StatusRed,
            route = Routes.PAYMENTS
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header (Greeting + Search + Role Pill)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.greeting_prefix), color = BrandBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.greeting_user), color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.greeting_sub), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = CardWhite, border = BorderStroke(1.dp, CardBorder), modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(shape = CircleShape, color = BrandBlueSoft, border = BorderStroke(1.dp, BrandBlueBorder), modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.role_badge), color = BrandBlue, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Dual KPI Cards (Attention Red + Active Deals Blue)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StatusRedSoft),
                border = BorderStroke(1.dp, StatusRedBorder)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("4", color = StatusRed, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.size(28.dp).background(StatusAmberSoft, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.PriorityHigh, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(stringResource(R.string.kpi_attention_title), color = StatusRed, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.kpi_attention_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall)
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
                        Text("12", color = BrandBlue, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.size(28.dp).background(Color(0xFFDBEAFE), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(stringResource(R.string.kpi_active_title), color = BrandBlue, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.kpi_active_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Quick Action Pills
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionPill(stringResource(R.string.chip_scan), BrandBlueSoft, BrandBlue) { onNavigate(Routes.SCANNER) }
            QuickActionPill(stringResource(R.string.chip_rfq), CardWhite, TextMain, CardBorder) { onNavigate(Routes.CREATE_RFQ) }
            QuickActionPill(stringResource(R.string.chip_docs), CardWhite, TextMain, CardBorder) { onNavigate(Routes.DOCUMENTS) }
            QuickActionPill(stringResource(R.string.chip_sync), StatusGreenSoft, StatusGreen) { onNavigate(Routes.SYNC) }
        }

        // Section Header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.today_tasks), color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.see_all), color = BrandBlue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }

        // Task Cards with 4dp Left Accent Bar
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

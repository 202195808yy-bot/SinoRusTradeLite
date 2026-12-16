package com.sinorus.tradelite.ui.order

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizedStage
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.navigation.Routes
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun OrderDetailScreen(
    viewModel: TradeAppViewModel,
    onNavigate: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    var selectedIdx by remember { mutableIntStateOf(0) }
    val activeOrder = state.orders.getOrNull(selectedIdx) ?: state.orders.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = activeOrder?.let { "${it.number} · ${localizedStatus(it.status)}" } ?: stringResource(R.string.order_detail_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextMain
        )

        if (state.orders.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.orders.forEachIndexed { idx, ord ->
                    FilterChip(
                        selected = idx == selectedIdx,
                        onClick = { selectedIdx = idx },
                        label = { Text(ord.number) }
                    )
                }
            }
        }

        activeOrder?.let { ord ->
            val totalStages = ord.stages.size.coerceAtLeast(1)
            val doneStages = ord.stages.count { it.status == "completed" }
            val progress = doneStages.toFloat() / totalStages.toFloat()
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ord.requestTitle ?: ord.number, fontWeight = FontWeight.Bold, color = TextMain)
                    Text(
                        text = stringResource(R.string.order_supplier_label, pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu)),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Text("${ord.totalAmount} ${ord.currency}", color = BrandBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.order_progress_label, doneStages, ord.stages.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = BrandBlue,
                        trackColor = BrandBlueSoft
                    )
                    state.lastSignatureSha256?.let { sig ->
                        Text(
                            text = "SHA-256: ${sig.take(24)}...",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(onClick = { onNavigate(Routes.SCANNER) }, label = { Text(stringResource(R.string.order_chip_scan), maxLines = 1) })
            AssistChip(onClick = { onNavigate(Routes.TRACKING) }, label = { Text(stringResource(R.string.order_chip_track), maxLines = 1) })
            AssistChip(onClick = { onNavigate(Routes.DOCUMENTS) }, label = { Text(stringResource(R.string.order_chip_docs), maxLines = 1) })
            AssistChip(onClick = { onNavigate(Routes.PAYMENTS) }, label = { Text(stringResource(R.string.order_chip_pay), maxLines = 1) })
        }

        val stages = activeOrder?.stages.orEmpty()
        stages.forEach { st ->
            val isDone = st.status == "completed"
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(localizedStage(st.stageCode), fontWeight = FontWeight.Bold, color = TextMain)
                        Text(
                            text = stringResource(R.string.stage_plan_label, st.plannedDate) +
                                (st.actualDate?.let { " · " + stringResource(R.string.stage_fact_label, it) } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    if (isDone) {
                        PillBadge(localizedStatus(st.status), StatusGreenSoft, StatusGreen)
                    } else if (activeOrder != null) {
                        Button(
                            onClick = { viewModel.completeStage(activeOrder.id, activeOrder.number, st.stageCode) }
                        ) {
                            Text(stringResource(R.string.stage_complete_btn), style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        PillBadge(localizedStatus(st.status), StatusAmberSoft, StatusAmber)
                    }
                }
            }
        }

        if (stages.isEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.order_empty_hint), modifier = Modifier.padding(14.dp), color = TextMuted)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

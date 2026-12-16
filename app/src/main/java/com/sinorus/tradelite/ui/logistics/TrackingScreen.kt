package com.sinorus.tradelite.ui.logistics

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun TrackingScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val shipment = state.shipments.firstOrNull()
    var location by remember { mutableStateOf("КПП Забайкальск — Таможня пройдена") }
    var statusCode by remember { mutableStateOf("CUSTOMS_CLEARED") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain) }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.tracking_title), color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(shipment?.let { "${it.number} · ${it.carrierNameRu ?: ""}" } ?: "Live Shipment Tracking", color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
            PillBadge(shipment?.status?.let { localizedStatus(it) } ?: "UC-09", StatusGreenSoft, StatusGreen)
        }

        shipment?.let { s ->
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${s.number} (${s.orderNumber ?: "Order #${s.order}"})", fontWeight = FontWeight.Bold, color = TextMain)
                    Text(stringResource(R.string.track_vehicle_label, s.vehicleNo ?: "—", s.trackingNo ?: "—"), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }

            s.events.forEach { ev ->
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PillBadge(ev.statusCode, BrandBlueSoft, BrandBlue)
                            Text(ev.eventAt?.take(16)?.replace("T", " ") ?: "", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text(ev.location, fontWeight = FontWeight.Medium, color = TextMain)
                    }
                }
            }

            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.track_add_event_title), fontWeight = FontWeight.Bold, color = TextMain)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(stringResource(R.string.track_location_label)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = statusCode, onValueChange = { statusCode = it }, label = { Text(stringResource(R.string.track_status_code_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    PrimaryBottomButton(
                        text = stringResource(R.string.track_submit_btn),
                        onClick = {
                            viewModel.addTrackingEvent(
                                shipmentId = s.id,
                                orderNumber = s.orderNumber ?: "TR-2026-0418",
                                location = location,
                                statusCode = statusCode
                            )
                        }
                    )
                }
            }
        } ?: CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.track_empty_hint), modifier = Modifier.padding(14.dp), color = TextMuted)
        }
        Spacer(Modifier.height(12.dp))
    }
}

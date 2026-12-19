package com.sinorus.tradelite.ui.logistics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

private val TRACKING_EDIT_ROLES = setOf("logistics", "customs", "supplier", "admin")

@Composable
fun TrackingScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val lang by LocaleHelper.currentLang.collectAsState()

    val roleCode = session?.roleCode?.lowercase().orEmpty()
    val canUpdateTracking = roleCode in TRACKING_EDIT_ROLES

    val shipment = state.shipments.firstOrNull { it.order == state.selectedOrderId }
        ?: state.shipments.firstOrNull()

    val statusOptions = listOf(
        "DEPARTED" to localizeTrackCode("DEPARTED", lang),
        "IN_TRANSIT" to localizeTrackCode("IN_TRANSIT", lang),
        "BORDER_ARRIVED" to localizeTrackCode("BORDER_ARRIVED", lang),
        "BORDER_CLEARED" to localizeTrackCode("BORDER_CLEARED", lang),
        "DELIVERED" to localizeTrackCode("DELIVERED", lang)
    )
    val hubPresets = when (lang) {
        "ru" -> listOf("МАПП Забайкальск", "Маньчжурия (КПП)", "Суйфэньхэ", "Москва · Таможенный терминал")
        "en" -> listOf("Zabaykalsk Border", "Manzhouli Port", "Suifenhe Port", "Moscow Customs Hub")
        else -> listOf("后贝加尔斯克口岸", "满洲里口岸", "绥芬河口岸", "莫斯科清关仓")
    }

    var selectedStatusCode by remember { mutableStateOf("BORDER_CLEARED") }
    var location by remember(lang) { mutableStateOf(hubPresets.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tracking_title),
                    color = TextMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val carrierLabel = shipment?.carrierNameRu?.let { localizeCarrierName(it, lang) }.orEmpty()
                val headerSub = when {
                    shipment != null && carrierLabel.isNotBlank() -> "${shipment.number} · $carrierLabel"
                    shipment != null -> shipment.number
                    else -> if (lang == "zh") "跨境物流追踪" else if (lang == "ru") "Отслеживание доставки" else "Live Shipment Tracking"
                }
                Text(headerSub, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PillBadge(shipment?.status?.let { localizedStatus(it) } ?: "UC-09", StatusGreenSoft, StatusGreen)
        }

        shipment?.let { s ->
            val currentStep = computeTrackingStep(s.status, s.events.map { it.statusCode })
            val steps = when (lang) {
                "ru" -> listOf("Отправлен", "Таможня", "В пути", "Доставлен")
                "en" -> listOf("Dispatched", "Customs", "In Transit", "Delivered")
                else -> listOf("已发车", "口岸清关", "干线在途", "已签收")
            }

            // Shipment summary & 4-stage cross-border progress card
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${s.number} · ${s.orderNumber ?: "#${s.order}"}",
                            fontWeight = FontWeight.Bold,
                            color = TextMain,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!canUpdateTracking) {
                            PillBadge(
                                text = if (lang == "zh") "只读追踪" else if (lang == "ru") "Просмотр" else "View only",
                                bg = BrandBlueSoft,
                                fg = BrandBlue
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.track_vehicle_label, s.vehicleNo ?: "—", s.trackingNo ?: "—"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    // 4-step milestone strip
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        steps.forEachIndexed { idx, stepLabel ->
                            val reached = idx <= currentStep
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(2.dp)
                                            .background(if (idx == 0) androidx.compose.ui.graphics.Color.Transparent else if (reached) BrandBlue else CardBorder)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(if (idx == currentStep) 11.dp else 8.dp)
                                            .background(if (reached) BrandBlue else CardBorder, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(2.dp)
                                            .background(if (idx == steps.lastIndex) androidx.compose.ui.graphics.Color.Transparent else if (idx < currentStep) BrandBlue else CardBorder)
                                    )
                                }
                                Text(
                                    text = stepLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (idx == currentStep) FontWeight.Bold else FontWeight.Normal,
                                    color = if (reached) BrandBlue else TextMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Timeline card
            val displayEvents = s.events
                .distinctBy { "${it.statusCode}|${it.location}|${formatTrackTime(it.eventAt)}" }
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = if (lang == "zh") "物流轨迹时间轴" else if (lang == "ru") "История перемещений" else "Tracking Timeline",
                        fontWeight = FontWeight.Bold,
                        color = TextMain,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    if (displayEvents.isEmpty()) {
                        Text(
                            text = if (lang == "zh") "暂无轨迹记录" else if (lang == "ru") "Событий трекинга пока нет" else "No tracking events yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        displayEvents.forEachIndexed { idx, ev ->
                            val isLast = idx == displayEvents.lastIndex
                            val isFirst = idx == 0
                            val statusLabel = localizeTrackCode(ev.statusCode, lang)
                            val cleanLocation = humanizeTrackLocation(ev.location, s.number, lang)
                            val dotColor = when (ev.statusCode.uppercase()) {
                                "DELIVERED", "BORDER_CLEARED", "CUSTOMS_CLEARED" -> StatusGreen
                                "SCANNED_CHECKPOINT" -> StatusAmber
                                else -> if (isFirst) BrandBlue else TextMuted
                            }
                            val badgeBg = when (ev.statusCode.uppercase()) {
                                "DELIVERED", "BORDER_CLEARED", "CUSTOMS_CLEARED" -> StatusGreenSoft
                                "SCANNED_CHECKPOINT" -> StatusAmberSoft
                                else -> BrandBlueSoft
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Column(
                                    modifier = Modifier.width(16.dp).fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Spacer(Modifier.height(6.dp))
                                    Box(modifier = Modifier.size(9.dp).background(dotColor, CircleShape))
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
                                        .padding(start = 8.dp, bottom = if (isLast) 0.dp else 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PillBadge(statusLabel, badgeBg, dotColor)
                                        Text(
                                            text = formatTrackTime(ev.eventAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    Text(
                                        text = cleanLocation,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isFirst) FontWeight.SemiBold else FontWeight.Normal,
                                        color = TextMain
                                    )
                                    if (!isLast) {
                                        HorizontalDivider(
                                            color = CardBorder.copy(alpha = 0.55f),
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Role-gated event entry form (R2/R3/R4/R6 only)
            if (canUpdateTracking) {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.track_add_event_title), fontWeight = FontWeight.Bold, color = TextMain)

                        Text(
                            text = if (lang == "zh") "选择物流状态" else if (lang == "ru") "Выберите статус" else "Select status",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            statusOptions.forEach { (code, label) ->
                                FilterChip(
                                    selected = selectedStatusCode == code,
                                    onClick = { selectedStatusCode = code },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandBlueSoft,
                                        selectedLabelColor = BrandBlue
                                    )
                                )
                            }
                        }

                        Text(
                            text = if (lang == "zh") "常用口岸 / 节点" else if (lang == "ru") "Типовые пункты" else "Quick hubs",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            hubPresets.forEach { preset ->
                                Surface(
                                    onClick = { location = preset },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (location == preset) BrandBlueSoft else androidx.compose.ui.graphics.Color.Transparent,
                                    border = BorderStroke(1.dp, if (location == preset) BrandBlue else CardBorder)
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (location == preset) BrandBlue else TextMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text(stringResource(R.string.track_location_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PrimaryBottomButton(
                            text = stringResource(R.string.track_submit_btn),
                            enabled = location.isNotBlank() && !state.isLoading,
                            onClick = {
                                viewModel.addTrackingEvent(
                                    shipmentId = s.id,
                                    orderNumber = s.orderNumber ?: "TR-2026-0402",
                                    location = location.trim(),
                                    statusCode = selectedStatusCode
                                )
                            }
                        )
                    }
                }
            }
        } ?: CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.track_empty_hint), modifier = Modifier.padding(14.dp), color = TextMuted)
        }
        Spacer(Modifier.height(12.dp))
    }
}

private fun localizeTrackCode(code: String, lang: String): String = when (code.uppercase()) {
    "DEPARTED" -> when (lang) { "ru" -> "Отправлен"; "en" -> "Dispatched"; else -> "已发车" }
    "IN_TRANSIT" -> when (lang) { "ru" -> "В пути"; "en" -> "In Transit"; else -> "运输途中" }
    "BORDER_ARRIVED" -> when (lang) { "ru" -> "Прибыл на границу"; "en" -> "At Border"; else -> "已抵达口岸" }
    "BORDER_CLEARED", "CUSTOMS_CLEARED" -> when (lang) { "ru" -> "Граница пройдена"; "en" -> "Border Cleared"; else -> "已通关放行" }
    "DELIVERED" -> when (lang) { "ru" -> "Доставлен"; "en" -> "Delivered"; else -> "已签收送达" }
    "SCANNED_CHECKPOINT" -> when (lang) { "ru" -> "Сканирование"; "en" -> "Scanned"; else -> "扫码核验" }
    else -> code
}

private fun localizeCarrierName(raw: String, lang: String): String {
    if (lang == "zh" && raw.contains("ЕвразияТрансЛогистик")) return "欧亚跨境物流有限公司"
    if (lang == "en" && raw.contains("ЕвразияТрансЛогистик")) return "EurasiaTransLogistics LLC"
    return raw
}

private fun computeTrackingStep(status: String, eventCodes: List<String>): Int {
    val all = (eventCodes + status).map { it.uppercase() }
    return when {
        all.any { it == "DELIVERED" || it == "COMPLETED" } -> 3
        all.any { it == "IN_TRANSIT" || it == "BORDER_CLEARED" || it == "CUSTOMS_CLEARED" } -> 2
        all.any { it == "BORDER_ARRIVED" || it == "CUSTOMS" } -> 1
        else -> 0
    }
}

private fun formatTrackTime(raw: String?): String {
    val norm = raw?.replace("T", " ")?.trim().orEmpty()
    return if (norm.length >= 16 && norm[4] == '-') norm.substring(5, 16) else norm.take(16)
}

private fun humanizeTrackLocation(raw: String, shipmentNo: String, lang: String): String {
    if (raw.contains("EAN/QR:") || (raw.contains("fn=") && raw.contains("s="))) {
        val amt = Regex("s=([0-9]+(?:\\.[0-9]+)?)").find(raw)?.groupValues?.getOrNull(1)
        return if (amt != null) {
            when (lang) {
                "ru" -> "Партия $shipmentNo: привязан чек по QR ($amt)"
                "en" -> "Batch $shipmentNo: receipt QR bound ($amt)"
                else -> "批次 $shipmentNo 扫码登记票据凭证（金额 $amt）"
            }
        } else {
            when (lang) {
                "ru" -> "Партия $shipmentNo: выполнено сканирование"
                "en" -> "Batch $shipmentNo: scan verified"
                else -> "批次 $shipmentNo 完成扫码核验"
            }
        }
    }
    return pickBilingualMessage(lang, raw)
}

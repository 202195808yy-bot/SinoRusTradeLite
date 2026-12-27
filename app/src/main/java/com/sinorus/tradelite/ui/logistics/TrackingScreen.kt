package com.sinorus.tradelite.ui.logistics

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.sinorus.tradelite.core.localizeTrackingLocation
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
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

private val TRACKING_EDIT_ROLES = setOf("logistics", "customs", "admin")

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

    val orderShipments = remember(state.shipments, state.selectedOrderId) {
        val scoped = state.shipments.filter { it.order == state.selectedOrderId }
        if (scoped.isNotEmpty()) scoped else state.shipments
    }
    var selectedShipmentId by remember(state.selectedOrderId, orderShipments.size) {
        mutableStateOf(orderShipments.firstOrNull()?.id)
    }
    var pickerOpen by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }
    val shipment = state.shipments.firstOrNull { it.id == selectedShipmentId }
        ?: orderShipments.firstOrNull()
        ?: state.shipments.firstOrNull()
    val currentOrderShipments = remember(state.shipments, shipment?.order) {
        val oid = shipment?.order
        if (oid != null) state.shipments.filter { it.order == oid }.sortedBy { it.batchIndex } else emptyList()
    }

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

    var selectedStatusCode by remember { mutableStateOf("IN_TRANSIT") }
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
                    text = when (lang) {
                        "ru" -> "Отслеживание груза"
                        "en" -> "Shipment Tracking"
                        else -> "物流跟踪"
                    },
                    color = TextMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val carrierLabel = shipment?.carrierNameRu?.let { raw ->
                    val orgMatch = state.organizations.firstOrNull { it.nameRu.equals(raw, ignoreCase = true) }
                    when {
                        lang == "zh" && !shipment.carrierNameCn.isNullOrBlank() -> shipment.carrierNameCn
                        lang == "zh" && !orgMatch?.nameCn.isNullOrBlank() -> orgMatch!!.nameCn
                        else -> localizeCarrierName(raw, lang)
                    }
                }.orEmpty()
                val headerSub = when {
                    shipment != null && carrierLabel.isNotBlank() -> "${shipment.number} · $carrierLabel"
                    shipment != null -> shipment.number
                    else -> if (lang == "zh") "跨境物流追踪" else if (lang == "ru") "Отслеживание доставки" else "Live Shipment Tracking"
                }
                Text(headerSub, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            shipment?.let { s ->
                PillBadge(localizedStatus(s.status), StatusGreenSoft, StatusGreen)
            }
        }

        state.bannerMessage?.let { rawMsg ->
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
                    Text(pickBilingualMessage(lang, rawMsg), color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("✕", color = StatusGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        state.errorMessage?.let { err ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusRedSoft,
                modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pickBilingualMessage(lang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("✕", color = StatusRed, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        // Compact searchable order/shipment selector (scales cleanly to 100+ shipments)
        if (state.shipments.size > 1) {
            val idxPos = (state.shipments.indexOfFirst { it.id == shipment?.id } + 1).coerceAtLeast(1)
            val selectorSummary = if (shipment != null) {
                val ordTag = shipment.orderNumber?.takeIf { it.isNotBlank() } ?: "#${shipment.order}"
                when (lang) {
                    "ru" -> "$ordTag · Партия ${shipment.batchIndex}/${shipment.totalBatches} · ${shipment.number} ($idxPos/${state.shipments.size})"
                    "en" -> "$ordTag · Batch ${shipment.batchIndex}/${shipment.totalBatches} · ${shipment.number} ($idxPos/${state.shipments.size})"
                    else -> "$ordTag · 第${shipment.batchIndex}/${shipment.totalBatches}批 · ${shipment.number} ($idxPos/${state.shipments.size})"
                }
            } else {
                when (lang) {
                    "ru" -> "Выбрать заказ / отгрузку"
                    "en" -> "Select order / shipment"
                    else -> "选择订单 / 运单"
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = com.sinorus.tradelite.core.designsystem.CardWhite,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { pickerOpen = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectorSummary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Only show batch chips belonging to the SINGLE active order (prevents duplicate "Партия 1" chips)
        if (currentOrderShipments.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currentOrderShipments.forEach { item ->
                    FilterChip(
                        selected = item.id == shipment?.id,
                        onClick = { selectedShipmentId = item.id },
                        label = {
                            val chipText = when (lang) {
                                "ru" -> "Партия ${item.batchIndex} · ${item.number}"
                                "en" -> "Batch ${item.batchIndex} · ${item.number}"
                                else -> "第${item.batchIndex}批 · ${item.number}"
                            }
                            Text(
                                chipText,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandBlueSoft,
                            selectedLabelColor = BrandBlue
                        )
                    )
                }
            }
        }

        if (pickerOpen) {
            val q = pickerQuery.trim().lowercase()
            val matched = remember(state.shipments, q) {
                if (q.isEmpty()) state.shipments
                else state.shipments.filter { s ->
                    s.number.lowercase().contains(q) ||
                        (s.orderNumber ?: "").lowercase().contains(q) ||
                        (s.trackingNo ?: "").lowercase().contains(q) ||
                        (s.vehicleNo ?: "").lowercase().contains(q) ||
                        (s.carrierNameRu ?: "").lowercase().contains(q) ||
                        (s.carrierNameCn ?: "").lowercase().contains(q)
                }
            }
            AlertDialog(
                onDismissRequest = {
                    pickerOpen = false
                    pickerQuery = ""
                },
                title = {
                    Text(
                        text = when (lang) {
                            "ru" -> "Выбор отгрузки (${state.shipments.size})"
                            "en" -> "Select Shipment (${state.shipments.size})"
                            else -> "选择物流批次 (${state.shipments.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pickerQuery,
                            onValueChange = { pickerQuery = it },
                            placeholder = {
                                Text(
                                    when (lang) {
                                        "ru" -> "Поиск: заказ, SHP, трек..."
                                        "en" -> "Search order, SHP, tracking..."
                                        else -> "搜索订单号 / SHP / 运单号..."
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted) },
                            trailingIcon = {
                                if (pickerQuery.isNotBlank()) {
                                    IconButton(onClick = { pickerQuery = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = null, tint = TextMuted)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(matched, key = { it.id }) { item ->
                                val isSelected = item.id == shipment?.id
                                val ordTag = item.orderNumber?.takeIf { it.isNotBlank() } ?: "#${item.order}"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) BrandBlueSoft else com.sinorus.tradelite.core.designsystem.CardWhite,
                                    border = BorderStroke(1.dp, if (isSelected) BrandBlue else CardBorder),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedShipmentId = item.id
                                        viewModel.selectOrder(item.order)
                                        pickerOpen = false
                                        pickerQuery = ""
                                    }
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$ordTag · ${item.number}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) BrandBlue else TextMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            PillBadge(localizedStatus(item.status), StatusGreenSoft, StatusGreen)
                                        }
                                        val bText = when (lang) {
                                            "ru" -> "Партия ${item.batchIndex}/${item.totalBatches} · ${item.trackingNo?.takeIf { it.isNotBlank() } ?: item.vehicleNo?.ifBlank { "—" } ?: "—"}"
                                            "en" -> "Batch ${item.batchIndex}/${item.totalBatches} · ${item.trackingNo?.takeIf { it.isNotBlank() } ?: item.vehicleNo?.ifBlank { "—" } ?: "—"}"
                                            else -> "第${item.batchIndex}/${item.totalBatches}批 · ${item.trackingNo?.takeIf { it.isNotBlank() } ?: item.vehicleNo?.ifBlank { "—" } ?: "—"}"
                                        }
                                        Text(bText, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        pickerOpen = false
                        pickerQuery = ""
                    }) {
                        Text(when (lang) { "ru" -> "Закрыть"; "en" -> "Close"; else -> "关闭" })
                    }
                }
            )
        }

        shipment?.let { s ->
            val currentStep = computeTrackingStep(s.status, s.events.map { it.statusCode })
            val steps = when (lang) {
                "ru" -> listOf("Отправлен", "В пути", "Таможня", "Доставлен")
                "en" -> listOf("Dispatched", "In Transit", "Customs", "Delivered")
                else -> listOf("已发车", "干线在途", "口岸清关", "已签收")
            }

            // Shipment summary & 4-stage cross-border progress card
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val batchLabel = when (lang) {
                            "ru" -> "Партия ${s.batchIndex} из ${s.totalBatches}"
                            "en" -> "Batch ${s.batchIndex} of ${s.totalBatches}"
                            else -> "第 ${s.batchIndex} 批（共 ${s.totalBatches} 批）"
                        }
                        Text(
                            text = "$batchLabel · ${s.number} · ${s.orderNumber ?: "#${s.order}"}",
                            fontWeight = FontWeight.Bold,
                            color = TextMain,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!canUpdateTracking) {
                            PillBadge(
                                text = if (lang == "zh") "只读追踪" else if (lang == "ru") "Просмотр" else "View only",
                                bg = BrandBlueSoft,
                                fg = BrandBlue
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modeText = when (s.transportMode.lowercase()) {
                            "rail" -> if (lang == "zh") "🚂 中俄铁路" else if (lang == "ru") "🚂 Ж/Д" else "🚂 Rail"
                            "sea" -> if (lang == "zh") "🚢 海运" else if (lang == "ru") "🚢 Море" else "🚢 Sea"
                            "air" -> if (lang == "zh") "✈️ 空运" else if (lang == "ru") "✈️ Авиа" else "✈️ Air"
                            else -> if (lang == "zh") "🚛 公路汽运" else if (lang == "ru") "🚛 Авто" else "🚛 Truck"
                        }
                        PillBadge(modeText, BrandBlueSoft, BrandBlue)
                        if (s.freightCost.isNotBlank() && roleCode in setOf("buyer", "supplier", "finance", "admin")) {
                            val payerText = if (s.freightPayer == "buyer") {
                                if (lang == "zh") "买方付" else if (lang == "ru") "Покупатель" else "Buyer"
                            } else {
                                if (lang == "zh") "卖方付" else if (lang == "ru") "Поставщик" else "Supplier"
                            }
                            PillBadge("${s.freightCost} ${s.freightCurrency} · $payerText", StatusAmberSoft, StatusAmber)
                        }
                    }
                    if (s.shippedQty.isNotBlank() || s.docRef.isNotBlank()) {
                        val batchMeta = buildList {
                            if (s.shippedQty.isNotBlank()) {
                                val qtyText = localizeTrackingLocation(lang, s.shippedQty)
                                add(if (lang == "zh") "实发：$qtyText" else if (lang == "ru") "Кол-во: $qtyText" else "Qty: $qtyText")
                            }
                            if (s.docRef.isNotBlank()) {
                                add(if (lang == "zh") "单证/箱唛：${s.docRef}" else if (lang == "ru") "Док: ${s.docRef}" else "Doc: ${s.docRef}")
                            }
                        }
                        Text(
                            text = batchMeta.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = BrandBlue
                        )
                    }
                    val vehicleTitle = when (s.transportMode.lowercase()) {
                        "rail" -> if (lang == "zh") "集装箱/班列" else if (lang == "ru") "Контейнер/Поезд" else "Container/Train"
                        "sea" -> if (lang == "zh") "集装箱/航次" else if (lang == "ru") "Контейнер/Судно" else "Container/Vessel"
                        "air" -> if (lang == "zh") "航班/主单" else if (lang == "ru") "Рейс/AWB" else "Flight/AWB"
                        else -> if (lang == "zh") "车牌" else if (lang == "ru") "ТС" else "Vehicle"
                    }
                    val trackTitle = if (lang == "zh") "运单号" else if (lang == "ru") "Трек" else "Tracking"
                    val trackVal = s.trackingNo?.takeIf { it.isNotBlank() } ?: if (lang == "zh") "待绑定" else if (lang == "ru") "не указан" else "Pending"
                    Text(
                        text = "$vehicleTitle：${s.vehicleNo?.ifBlank { "—" } ?: "—"} · $trackTitle：$trackVal",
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

            // Timeline card (newest event first)
            val displayEvents = s.events
                .sortedByDescending { it.eventAt }
                .distinctBy { "${it.statusCode}|${it.location}|${formatTrackTime(it.eventAt)}" }
            val localizedEventTexts = remember(displayEvents, s.number, lang) {
                displayEvents.map { ev -> localizeTrackingLocation(lang, humanizeTrackLocation(ev.location, s.number, lang)) }
            }
            LaunchedEffect(localizedEventTexts, lang) {
                viewModel.ensureDynamicTranslations(localizedEventTexts, lang)
            }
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
                            val baseLocation = localizedEventTexts.getOrElse(idx) {
                                localizeTrackingLocation(lang, humanizeTrackLocation(ev.location, s.number, lang))
                            }
                            val cleanLocation = state.dynamicTranslations["$lang|${baseLocation.trim()}"] ?: baseLocation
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

            // Role-gated third-party carrier API extension + manual entry (R3/R4/R6 only)
            if (canUpdateTracking) {
                val carrierProviders = remember(lang) {
                    listOf(
                        "rzd_rail" to when (lang) { "ru" -> "РЖД / ЖД"; "en" -> "RZD Rail"; else -> "俄铁/中欧班列" },
                        "17track" to when (lang) { "ru" -> "17TRACK"; "en" -> "17TRACK"; else -> "17TRACK 聚合" },
                        "cdek" to when (lang) { "ru" -> "СДЭК (CDEK)"; "en" -> "CDEK"; else -> "CDEK 俄境专线" },
                        "sf_intl" to when (lang) { "ru" -> "SF Express"; "en" -> "SF Intl"; else -> "顺丰国际" }
                    )
                }
                val defaultProvider = if (s.transportMode.equals("rail", ignoreCase = true)) "rzd_rail" else "17track"
                var selectedProvider by remember(s.id, s.transportMode) { mutableStateOf(defaultProvider) }
                var carrierTrackingNo by remember(s.id, s.trackingNo) { mutableStateOf(s.trackingNo.orEmpty()) }

                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (lang) {
                                    "ru" -> "Синхронизация с перевозчиком"
                                    "en" -> "Carrier API Sync"
                                    else -> "第三方运单接口同步"
                                },
                                fontWeight = FontWeight.Bold,
                                color = TextMain
                            )
                            PillBadge(
                                text = when (lang) {
                                    "ru" -> "API-расширение"
                                    "en" -> "API Hook"
                                    else -> "接口预留"
                                },
                                bg = BrandBlueSoft,
                                fg = BrandBlue
                            )
                        }
                        Text(
                            text = when (lang) {
                                "ru" -> "Привяжите трек-номер для автоматического получения событий (требуется API-ключ на сервере)."
                                "en" -> "Bind a carrier tracking number to pull milestones automatically once server API keys are configured."
                                else -> "绑定承运商运单号后，配置服务端 API 密钥即可自动拉取第三方物流轨迹。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            carrierProviders.forEach { (code, label) ->
                                FilterChip(
                                    selected = selectedProvider == code,
                                    onClick = { selectedProvider = code },
                                    label = { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandBlueSoft,
                                        selectedLabelColor = BrandBlue
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = carrierTrackingNo,
                            onValueChange = { carrierTrackingNo = it },
                            label = {
                                Text(
                                    when (lang) {
                                        "ru" -> "Трек-номер перевозчика"
                                        "en" -> "Carrier tracking number"
                                        else -> "第三方运单号"
                                    }
                                )
                            },
                            placeholder = { Text("e.g. CDEK-1029384756") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.syncCarrierTracking(
                                    shipmentId = s.id,
                                    provider = selectedProvider,
                                    trackingNo = carrierTrackingNo
                                )
                            },
                            enabled = carrierTrackingNo.isNotBlank() && !state.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = when (lang) {
                                    "ru" -> "Привязать и синхронизировать"
                                    "en" -> "Bind & Sync Carrier Tracking"
                                    else -> "绑定运单并尝试同步轨迹"
                                },
                                color = BrandBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.track_add_event_title), fontWeight = FontWeight.Bold, color = TextMain)
                        Text(
                            text = when (lang) {
                                "ru" -> "Для автоперевозок и КПП без открытого API события вводятся логистом или таможенным брокером."
                                "en" -> "For cross-border trucking lines without open APIs, logistics or customs staff report milestones manually."
                                else -> "无第三方接口的跨境汽运/口岸专线，由物流专员或报关代理手动补录节点。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )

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
                                    label = { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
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
    if (lang == "ru") return raw
    val lower = raw.lowercase()
    return when {
        lower.contains("евразиятранслогистик") -> if (lang == "en") "EurasiaTransLogistics LLC" else "欧亚跨境物流有限公司"
        lower.contains("иу хэнтун") -> if (lang == "en") "Yiwu Hengtong Daily Goods Co., Ltd." else "义乌恒通日用百货有限公司"
        lower.contains("шэньчжэнь хуачэнь") || lower.contains("шэньчжэнь") -> if (lang == "en") "Shenzhen Huachen Electronics Co., Ltd." else "深圳华辰电子科技有限公司"
        lower.contains("волга-импорт") || lower.contains("волга") -> if (lang == "en") "Volga-Import LLC" else "伏尔加进口贸易有限公司"
        else -> raw
    }
}

private fun computeTrackingStep(status: String, eventCodes: List<String>): Int {
    val codes = eventCodes.map { it.uppercase() }
    val normStatus = status.uppercase()
    return when {
        codes.any { it == "DELIVERED" || it == "COMPLETED" } || normStatus == "DELIVERED" || normStatus == "COMPLETED" -> 3
        codes.any { it == "BORDER_ARRIVED" || it == "BORDER_CLEARED" || it == "CUSTOMS_CLEARED" || it == "CUSTOMS" } -> 2
        codes.any { it == "IN_TRANSIT" } -> 1
        codes.isEmpty() && normStatus == "IN_TRANSIT" -> 1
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
    val dispatchMatch = Regex("^Отгрузка партии\\s+([^·]+?)(?:\\s*·\\s*(.+))?$").find(raw.trim())
    if (dispatchMatch != null) {
        val shpNo = dispatchMatch.groupValues[1].trim()
        val qty = dispatchMatch.groupValues.getOrNull(2)?.trim().orEmpty()
        return when (lang) {
            "ru" -> raw
            "en" -> if (qty.isNotBlank()) "Batch $shpNo dispatched ($qty pcs)" else "Batch $shpNo dispatched"
            else -> if (qty.isNotBlank()) "批次 $shpNo 已发车（$qty 件）" else "批次 $shpNo 已发车"
        }
    }
    return localizeTrackingLocation(lang, raw)
}

package com.sinorus.tradelite.ui.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.formatQtyDisplay
import com.sinorus.tradelite.core.localizedStage
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.ui.TradeAppViewModel
import java.text.NumberFormat
import java.util.Locale

private val STAGE_PREFIX_REGEX = Regex("^\\d+\\.\\s*")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderListScreen(
    viewModel: TradeAppViewModel,
    onOpenOrderDetail: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val roleCode = session?.roleCode ?: "buyer"
    val canCommercial = roleCode in setOf("buyer", "supplier", "finance", "admin")

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    fun effectiveStatus(ord: com.sinorus.tradelite.core.network.OrderDto): String {
        val raw = ord.status.lowercase()
        if (raw == "cancelled" || raw == "disputed" || raw == "completed") return raw
        val doneCodes = ord.stages.filter { it.status.equals("completed", ignoreCase = true) }.map { it.stageCode.uppercase() }.toSet()
        return when {
            (ord.stages.isNotEmpty() && doneCodes.size == ord.stages.size) || "SETTLED" in doneCodes -> "completed"
            "DELIVERED" in doneCodes -> "delivered"
            "CUSTOMS" in doneCodes -> "customs"
            "DISPATCHED" in doneCodes -> "shipped"
            !ord.signedAt.isNullOrBlank() || doneCodes.isNotEmpty() -> "in_progress"
            else -> raw.ifBlank { "created" }
        }
    }

    val filteredOrders = remember(state.orders, searchQuery, statusFilter) {
        state.orders.filter { ord ->
            val eff = effectiveStatus(ord)
            val matchesStatus = statusFilter == "all" || eff == statusFilter
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                ord.number.lowercase().contains(q) ||
                (ord.requestTitle ?: "").lowercase().contains(q) ||
                (ord.requestTitleTranslated ?: "").lowercase().contains(q) ||
                (ord.supplierCompanyCn ?: "").lowercase().contains(q) ||
                (ord.supplierCompanyRu ?: "").lowercase().contains(q) ||
                (ord.buyerCompanyCn ?: "").lowercase().contains(q) ||
                (ord.buyerCompanyRu ?: "").lowercase().contains(q) ||
                (ord.createdAt ?: "").lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    val orderDynamicInputs = remember(filteredOrders, currentLang, roleCode) {
        buildList {
            filteredOrders.forEach { ord ->
                add(pickTranslatedTitle(currentLang, ord.requestTitle, ord.requestTitleTranslated, ord.number))
                val cp = if (roleCode == "supplier") {
                    pickByLang(currentLang, ord.buyerCompanyCn, ord.buyerCompanyRu, "")
                } else {
                    pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu, "")
                }
                if (cp.isNotBlank()) add(cp)
            }
        }.filter { it.isNotBlank() }.distinct()
    }
    LaunchedEffect(orderDynamicInputs, currentLang) {
        viewModel.ensureDynamicTranslations(orderDynamicInputs, currentLang)
    }

    val activeOrdersCount = state.orders.count { effectiveStatus(it) !in setOf("completed", "cancelled") }
    val completedOrdersCount = state.orders.count { effectiveStatus(it) == "completed" }
    val totalOpenIncidents = state.incidents.count { it.status.lowercase() in setOf("open", "in_progress") }
    val totalPortfolioValue = remember(state.orders) {
        state.orders.sumOf { it.totalAmount.replace(",", "").trim().toDoubleOrNull() ?: 0.0 }
    }

    PullToRefreshBox(
        isRefreshing = state.isManualRefreshing,
        onRefresh = { viewModel.refreshAll(manual = true) },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pickByLang(currentLang, "订单管理", "Заказы", "Orders"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextMain
                        )
                        PillBadge(
                            text = pickByLang(
                                currentLang,
                                "共 ${filteredOrders.size} 笔",
                                "Всего: ${filteredOrders.size}",
                                "${filteredOrders.size} orders"
                            ),
                            bg = BrandBlueSoft,
                            fg = BrandBlue
                        )
                    }

                    // Compact 3-cell Portfolio Summary Strip
                    if (state.orders.isNotEmpty()) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrderSummaryCell(
                                    value = "$activeOrdersCount",
                                    label = pickByLang(currentLang, "进行中", "В работе", "Active"),
                                    valueColor = BrandBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(1.dp).height(26.dp).background(CardBorder))
                                OrderSummaryCell(
                                    value = "$completedOrdersCount",
                                    label = pickByLang(currentLang, "已完成", "Завершено", "Done"),
                                    valueColor = StatusGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(1.dp).height(26.dp).background(CardBorder))
                                when {
                                    totalOpenIncidents > 0 -> {
                                        OrderSummaryCell(
                                            value = "$totalOpenIncidents",
                                            label = pickByLang(currentLang, "异常预警", "Инциденты", "Alerts"),
                                            valueColor = StatusRed,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    canCommercial -> {
                                        OrderSummaryCell(
                                            value = formatCompactOrderTotal(totalPortfolioValue, currentLang),
                                            label = pickByLang(currentLang, "订单总额", "Сумма", "Total"),
                                            valueColor = TextMain,
                                            valueFontSize = 15.sp,
                                            modifier = Modifier.weight(1.25f)
                                        )
                                    }
                                    else -> {
                                        OrderSummaryCell(
                                            value = "${state.orders.size}",
                                            label = pickByLang(currentLang, "全部订单", "Всего", "All"),
                                            valueColor = TextMain,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sleek Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.order_filter_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = null, tint = TextMuted)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardWhite,
                            unfocusedContainerColor = CardWhite,
                            unfocusedBorderColor = CardBorder,
                            focusedBorderColor = BrandBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Smart compact filter pills (hide zero-count statuses unless selected)
                    val allCandidateStates = listOf("all", "created", "in_progress", "shipped", "customs", "delivered", "completed", "disputed", "cancelled")
                    val visibleFilterStates = allCandidateStates.filter { st ->
                        st == "all" || st == statusFilter || state.orders.any { effectiveStatus(it) == st }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleFilterStates.forEach { st ->
                            val count = if (st == "all") state.orders.size else state.orders.count { effectiveStatus(it) == st }
                            val selected = statusFilter == st
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) BrandBlue else CardWhite,
                                border = if (selected) null else BorderStroke(1.dp, CardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { statusFilter = st }
                            ) {
                                Text(
                                    text = if (count > 0) "${localizedStatus(st)} ($count)" else localizedStatus(st),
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
            }

            if (filteredOrders.isEmpty()) {
                item(key = "empty_orders") {
                    CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = TextMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (state.orders.isEmpty()) {
                                    stringResource(R.string.order_empty_hint)
                                } else {
                                    pickByLang(currentLang, "没有符合筛选条件的订单", "Заказы по фильтру не найдены", "No orders match your filter")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank() || statusFilter != "all") {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        statusFilter = "all"
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(pickByLang(currentLang, "重置筛选", "Сбросить фильтр", "Reset Filter"))
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredOrders, key = { it.id }) { ord ->
                    val totalStages = ord.stages.size.coerceAtLeast(1)
                    val doneStages = ord.stages.count { it.status == "completed" }
                    val progress = doneStages.toFloat() / totalStages.toFloat()
                    val currentStage = ord.stages.firstOrNull { it.status != "completed" }
                    val baseTitle = pickTranslatedTitle(currentLang, ord.requestTitle, ord.requestTitleTranslated, ord.number)
                    val displayTitle = state.dynamicTranslations["$currentLang|${baseTitle.trim()}"] ?: baseTitle
                    val qtyPart = if (!ord.requestQty.isNullOrBlank()) {
                        " · ${formatQtyDisplay(ord.requestQty)} ${localizedUnit(currentLang, ord.requestUnit)}"
                    } else ""
                    val baseCounterparty = if (roleCode == "supplier") {
                        pickByLang(currentLang, ord.buyerCompanyCn, ord.buyerCompanyRu)
                    } else {
                        pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu)
                    }
                    val counterpartyName = state.dynamicTranslations["$currentLang|${baseCounterparty.trim()}"] ?: baseCounterparty
                    val dateLabel = ord.createdAt?.take(10).orEmpty()
                    val openIncidents = state.incidents.count { it.order == ord.id && it.status.lowercase() in setOf("open", "in_progress") }
                    val effStatus = effectiveStatus(ord)
                    val (badgeBg, badgeFg) = when (effStatus) {
                        "completed", "delivered" -> StatusGreenSoft to StatusGreen
                        "in_progress", "shipped", "customs" -> BrandBlueSoft to BrandBlue
                        "disputed", "cancelled" -> StatusRedSoft to StatusRed
                        else -> StatusAmberSoft to StatusAmber
                    }
                    val stageSummary = if (currentStage != null) {
                        val stageName = localizedStage(currentStage.stageCode).replace(STAGE_PREFIX_REGEX, "")
                        "$stageName · $doneStages/${ord.stages.size}"
                    } else {
                        "${pickByLang(currentLang, "全部完成", "Завершён", "Completed")} · $doneStages/${ord.stages.size}"
                    }

                    CleanWhiteCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            viewModel.selectOrder(ord.id)
                            onOpenOrderDetail()
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ord.number,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (openIncidents > 0) {
                                        PillBadge(
                                            text = pickByLang(currentLang, "$openIncidents 项异常", "Инциденты: $openIncidents", "$openIncidents alert"),
                                            bg = StatusRedSoft,
                                            fg = StatusRed
                                        )
                                    }
                                    PillBadge(localizedStatus(effStatus), badgeBg, badgeFg)
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = "$displayTitle$qtyPart",
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Business,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = counterpartyName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (dateLabel.isNotBlank()) {
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (canCommercial) {
                                    Text(
                                        text = formatOrderAmount(ord.totalAmount, ord.currency),
                                        color = TextMain,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                } else {
                                    Spacer(Modifier.size(1.dp))
                                }
                                Text(
                                    text = stageSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (currentStage == null) StatusGreen else BrandBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (effStatus == "completed") StatusGreen else BrandBlue,
                                trackColor = if (effStatus == "completed") StatusGreenSoft else BrandBlueSoft,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
            }
            item(key = "bottom_space") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun OrderSummaryCell(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    valueFontSize: androidx.compose.ui.unit.TextUnit = 18.sp
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp, horizontal = 4.dp),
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

private fun formatCompactOrderTotal(numeric: Double, lang: String): String {
    if (numeric <= 0.0) return "¥0"
    return when {
        numeric >= 1_000_000.0 && lang == "zh" -> String.format(Locale.US, "¥%.1f万", numeric / 10_000.0)
        numeric >= 1_000_000.0 -> String.format(Locale.US, "¥%.1fM", numeric / 1_000_000.0)
        else -> "¥" + NumberFormat.getIntegerInstance(Locale.US).format(numeric.toLong())
    }
}

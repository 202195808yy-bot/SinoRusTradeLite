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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.formatQtyDisplay
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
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
import com.sinorus.tradelite.ui.TradeAppViewModel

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

    val filteredOrders = state.orders.filter { ord ->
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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

        // Compact search & status filter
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
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val filterStates = buildList {
                addAll(listOf("all", "created", "in_progress", "shipped", "customs", "delivered", "completed"))
                if (state.orders.any { effectiveStatus(it) == "disputed" }) add("disputed")
                if (state.orders.any { effectiveStatus(it) == "cancelled" }) add("cancelled")
            }
            filterStates.forEach { st ->
                val count = if (st == "all") state.orders.size else state.orders.count { effectiveStatus(it) == st }
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = {
                        Text(
                            text = if (count > 0) "${localizedStatus(st)} ($count)" else localizedStatus(st),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (state.orders.isEmpty()) {
                            stringResource(R.string.order_empty_hint)
                        } else {
                            pickByLang(currentLang, "没有符合筛选条件的订单", "Заказы по фильтру не найдены", "No orders match your filter")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    if (searchQuery.isNotBlank() || statusFilter != "all") {
                        OutlinedButton(onClick = {
                            searchQuery = ""
                            statusFilter = "all"
                        }) {
                            Text(pickByLang(currentLang, "重置筛选", "Сбросить фильтр", "Reset Filter"))
                        }
                    }
                }
            }
        } else {
            filteredOrders.forEach { ord ->
                val totalStages = ord.stages.size.coerceAtLeast(1)
                val doneStages = ord.stages.count { it.status == "completed" }
                val progress = doneStages.toFloat() / totalStages.toFloat()
                val displayTitle = pickTranslatedTitle(currentLang, ord.requestTitle, ord.requestTitleTranslated, ord.number)
                val qtyPart = if (!ord.requestQty.isNullOrBlank()) {
                    " · ${formatQtyDisplay(ord.requestQty)} ${localizedUnit(currentLang, ord.requestUnit)}"
                } else ""
                val counterparty = if (roleCode == "supplier") {
                    val buyer = pickByLang(currentLang, ord.buyerCompanyCn, ord.buyerCompanyRu)
                    pickByLang(currentLang, "采购商：$buyer", "Закупщик: $buyer", "Buyer: $buyer")
                } else {
                    val supplier = pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu)
                    stringResource(R.string.order_supplier_label, supplier)
                }
                val openIncidents = state.incidents.count { it.order == ord.id && it.status == "open" }
                val effStatus = effectiveStatus(ord)
                val (badgeBg, badgeFg) = when (effStatus) {
                    "completed", "delivered" -> StatusGreenSoft to StatusGreen
                    "in_progress", "shipped", "customs" -> BrandBlueSoft to BrandBlue
                    "disputed", "cancelled" -> StatusRedSoft to StatusRed
                    else -> StatusAmberSoft to StatusAmber
                }

                CleanWhiteCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        viewModel.selectOrder(ord.id)
                        onOpenOrderDetail()
                    }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = counterparty,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canCommercial) {
                                Text(
                                    text = formatOrderAmount(ord.totalAmount, ord.currency),
                                    color = BrandBlue,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            } else {
                                Spacer(Modifier.size(1.dp))
                            }
                            Text(
                                text = stringResource(R.string.order_progress_label, doneStages, ord.stages.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = BrandBlue,
                            trackColor = BrandBlueSoft
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

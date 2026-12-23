package com.sinorus.tradelite.ui.sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineSyncScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val queue by viewModel.syncQueueFlow.collectAsState()
    val lang by LocaleHelper.currentLang.collectAsState()

    val pendingCount = queue.count { it.status == "pending" }
    val appliedCount = queue.count { it.status == "applied" }
    val conflictCount = queue.count { it.status == "conflict" || it.status == "rejected" }

    var statusFilter by remember { mutableStateOf("all") }
    var showAllRecords by remember { mutableStateOf(false) }

    val filteredQueue = remember(queue, statusFilter) {
        when (statusFilter) {
            "pending" -> queue.filter { it.status == "pending" }
            "applied" -> queue.filter { it.status == "applied" }
            "conflict" -> queue.filter { it.status == "conflict" || it.status == "rejected" }
            else -> queue
        }
    }
    val visibleQueue = if (showAllRecords) filteredQueue else filteredQueue.take(10)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header (clean title without duplicate "(UC-13)" technical IDs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pickByLang(lang, "离线同步队列", "Очередь синхронизации", "Offline Sync Queue"),
                    color = TextMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pickByLang(
                        lang,
                        "本地离线缓存 · 断网自动重传",
                        "Локальный кэш · автосинхронизация",
                        "Local cache · auto-retry when online"
                    ),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PillBadge(
                text = pickByLang(
                    lang,
                    if (state.isOnline) "在线已连" else "离线模式",
                    if (state.isOnline) "Онлайн" else "Офлайн",
                    if (state.isOnline) "Online" else "Offline"
                ),
                bg = if (state.isOnline) StatusGreenSoft else StatusAmberSoft,
                fg = if (state.isOnline) StatusGreen else StatusAmber
            )
        }

        if (!state.isOnline) {
            OfflineBanner(state.errorMessage ?: stringResource(R.string.offline_banner))
        }
        state.bannerMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = pickBilingualMessage(lang, msg),
                    color = StatusGreen,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Top Summary & Action Card (keeps Sync Now + Demo Enqueue immediately reachable above history)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (pendingCount == 0 && conflictCount == 0) {
                                pickByLang(lang, "所有操作已同步完成", "Все операции синхронизированы", "All operations synced")
                            } else {
                                pickByLang(
                                    lang,
                                    "待同步 $pendingCount 条" + if (conflictCount > 0) " · 冲突 $conflictCount 条" else "",
                                    "В очереди: $pendingCount" + if (conflictCount > 0) " · Конфликтов: $conflictCount" else "",
                                    "$pendingCount pending" + if (conflictCount > 0) " · $conflictCount conflict" else ""
                                )
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (conflictCount > 0) StatusRed else if (pendingCount > 0) BrandBlue else StatusGreen
                        )
                        Text(
                            text = pickByLang(
                                lang,
                                "累计记录 ${queue.size} 条（已同步 $appliedCount）",
                                "Всего записей: ${queue.size} (синхронизировано: $appliedCount)",
                                "${queue.size} total records ($appliedCount synced)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Button(
                        onClick = { viewModel.syncNow() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) {
                        Text(
                            text = pickByLang(lang, "立即同步", "Синхр.", "Sync Now"),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.enqueueDemoOfflineOp() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text(
                        text = pickByLang(
                            lang,
                            "+ 写入一条演示离线操作",
                            "+ Добавить тестовую офлайн-операцию",
                            "+ Enqueue Demo Offline Operation"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Filter Chips
        if (queue.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                val filters = listOf(
                    "all" to pickByLang(lang, "全部 (${queue.size})", "Все (${queue.size})", "All (${queue.size})"),
                    "pending" to pickByLang(lang, "待发送 ($pendingCount)", "В очереди ($pendingCount)", "Pending ($pendingCount)"),
                    "applied" to pickByLang(lang, "已同步 ($appliedCount)", "Готово ($appliedCount)", "Synced ($appliedCount)")
                ) + if (conflictCount > 0) {
                    listOf("conflict" to pickByLang(lang, "冲突 ($conflictCount)", "Конфликт ($conflictCount)", "Conflict ($conflictCount)"))
                } else emptyList()

                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = {
                            statusFilter = key
                            showAllRecords = false
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        if (visibleQueue.isEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (queue.isEmpty()) {
                        stringResource(R.string.sync_empty_hint)
                    } else {
                        pickByLang(lang, "当前筛选下暂无记录", "Нет записей по выбранному фильтру", "No records in this filter")
                    },
                    modifier = Modifier.padding(14.dp),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            visibleQueue.forEachIndexed { idx, op ->
                val applied = op.status == "applied"
                val conflict = op.status == "conflict" || op.status == "rejected"
                val badgeBg = when {
                    applied -> StatusGreenSoft
                    conflict -> StatusRedSoft
                    else -> BrandBlueSoft
                }
                val badgeFg = when {
                    applied -> StatusGreen
                    conflict -> StatusRed
                    else -> BrandBlue
                }
                val actionTitle = localizeSyncAction(op.operation, op.entity, lang)
                val cleanSummary = localizeSyncSummary(op.summary, lang)

                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(badgeBg, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${idx + 1}", color = badgeFg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$actionTitle · ${op.orderNumber}",
                                    color = TextMain,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                PillBadge(
                                    text = localizedStatus(op.status),
                                    bg = badgeBg,
                                    fg = badgeFg
                                )
                            }
                            if (cleanSummary.isNotBlank()) {
                                Text(
                                    text = cleanSummary,
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "UID ${op.operationUid.take(8)}",
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            if (filteredQueue.size > 10) {
                TextButton(
                    onClick = { showAllRecords = !showAllRecords },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showAllRecords) {
                            pickByLang(lang, "收起历史记录 ▲", "Свернуть ▲", "Show less ▲")
                        } else {
                            pickByLang(
                                lang,
                                "展开其余 ${filteredQueue.size - 10} 条历史记录 ▾",
                                "Показать ещё ${filteredQueue.size - 10} ▾",
                                "Show ${filteredQueue.size - 10} more records ▾"
                            )
                        },
                        color = BrandBlue,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

private fun localizeSyncAction(operation: String, entity: String, lang: String): String {
    val op = operation.trim().lowercase()
    val ent = entity.trim().lowercase()
    return when (ent) {
        "requests", "request", "rfq" -> pickByLang(lang, "创建询价单", "Запрос КП", "Create RFQ")
        "offers", "offer" -> pickByLang(lang, "提交报价单", "Подача КП", "Submit Offer")
        "orders", "order" -> pickByLang(lang, "签署确认订单", "Оформление заказа", "Create Order")
        "order_stages", "stages", "stage" -> pickByLang(lang, "更新履约阶段", "Этап заказа", "Update Stage")
        "documents", "document" -> pickByLang(lang, "上传单证", "Загрузка документа", "Upload Document")
        "shipments", "shipment" -> pickByLang(lang, "登记批次发运", "Отгрузка партии", "Create Shipment")
        "tracking_events", "tracking" -> pickByLang(lang, "更新物流节点", "Событие трекинга", "Tracking Event")
        "payments", "payment" -> pickByLang(lang, "结算付款操作", "Операция оплаты", "Payment Update")
        "messages", "message" -> pickByLang(lang, "发送交易消息", "Сообщение в чат", "Send Message")
        "incidents", "incident" -> pickByLang(lang, "上报履约异常", "Инцидент", "Report Incident")
        "barcodes", "scan" -> pickByLang(lang, "扫码核验记录", "Сканирование кода", "Barcode Scan")
        else -> "${op.uppercase()} $ent"
    }
}

private fun localizeSyncSummary(raw: String, lang: String): String {
    var s = raw.trim()
    if (s.isEmpty()) return ""
    return when {
        lang.startsWith("zh", ignoreCase = true) -> s
            .replace("Upload ", "上传文件：")
            .replace("E-Sign 63-FZ ", "63-ФЗ 电子签章 ")
            .replace("RFQ: ", "询价：")
            .replace("Offline stage check", "离线阶段核验")
        lang.startsWith("ru", ignoreCase = true) -> s
            .replace("Upload ", "Файл: ")
            .replace("E-Sign 63-FZ ", "ПЭП 63-ФЗ ")
            .replace("RFQ: ", "Запрос: ")
            .replace("Offline stage check", "Офлайн-отметка этапа")
        else -> s
    }
}

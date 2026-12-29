package com.sinorus.tradelite.ui.sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.sinorus.tradelite.core.designsystem.OfflineBanner
import com.sinorus.tradelite.core.designsystem.PageBg
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.localizeTrackingLocation
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.network.MessageThreadDto
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val LOCAL_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
private val REGEX_STAGE = Regex("""^Complete stage\s+([A-Za-z0-9_]+)$""", RegexOption.IGNORE_CASE)
private val REGEX_BARCODE = Regex("""^Barcode scan:\s*(.+)$""", RegexOption.IGNORE_CASE)
private val REGEX_SUBMIT_PAY = Regex("""^Submit payment\s+#(\d+)\s*\((.*)\)$""", RegexOption.IGNORE_CASE)
private val REGEX_CONFIRM_PAY = Regex("""^Confirm payment\s+#(\d+)\s*\((.*)\)$""", RegexOption.IGNORE_CASE)
private val REGEX_UPLOAD = Regex("""^Upload\s+(.+?)\s*\(SHA-256\s+([a-fA-F0-9]+)\)$""", RegexOption.IGNORE_CASE)
private val REGEX_RFQ = Regex("""^RFQ:\s*(.+)$""", RegexOption.IGNORE_CASE)
private val REGEX_ESIGN = Regex("""^E-Sign 63-FZ SHA-256:\s*(.+)$""", RegexOption.IGNORE_CASE)

@OptIn(ExperimentalMaterial3Api::class)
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

    // Smart ordering: pending & conflict first (newest first), then applied (newest first)
    val sortedQueue = remember(queue) {
        queue.sortedWith(
            compareBy<com.sinorus.tradelite.core.database.SyncLogEntity> {
                when (it.status) {
                    "conflict", "rejected" -> 0
                    "pending" -> 1
                    else -> 2
                }
            }.thenByDescending { it.clientTsIso }
        )
    }

    val filteredQueue = remember(sortedQueue, statusFilter) {
        when (statusFilter) {
            "pending" -> sortedQueue.filter { it.status == "pending" }
            "applied" -> sortedQueue.filter { it.status == "applied" }
            "conflict" -> sortedQueue.filter { it.status == "conflict" || it.status == "rejected" }
            else -> sortedQueue
        }
    }
    val visibleQueue = if (showAllRecords) filteredQueue else filteredQueue.take(12)

    val dynamicCandidates = remember(visibleQueue, lang) {
        visibleQueue
            .filter { !it.entity.equals("messages", ignoreCase = true) }
            .map { localizeSyncSummary(it.summary, lang) }
            .filter { it.isNotBlank() }
            .distinct()
    }
    LaunchedEffect(dynamicCandidates, lang) {
        if (dynamicCandidates.isNotEmpty()) {
            viewModel.ensureDynamicTranslations(dynamicCandidates, lang)
        }
    }

    val effectiveFilter = if (statusFilter == "conflict" && conflictCount == 0) "all" else statusFilter

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
    ) {
        // Unified Top Bar
        Surface(
            color = CardWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = pickByLang(lang, "返回", "Назад", "Back"),
                        tint = TextMain
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pickByLang(lang, "离线同步", "Синхронизация", "Offline Sync"),
                        color = TextMain,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pickByLang(
                            lang,
                            "本地队列 · 断网暂存与自动重传",
                            "Локальная очередь · автоповтор онлайн",
                            "Local queue · auto-retry when online"
                        ),
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (state.isOnline) StatusGreenSoft else StatusAmberSoft,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(if (state.isOnline) StatusGreen else StatusAmber, CircleShape)
                        )
                        Text(
                            text = pickByLang(
                                lang,
                                if (state.isOnline) "在线" else "离线",
                                if (state.isOnline) "Онлайн" else "Офлайн",
                                if (state.isOnline) "Online" else "Offline"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.isOnline) StatusGreen else StatusAmber,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isManualRefreshing,
            onRefresh = {
                if (pendingCount > 0) viewModel.syncNow() else viewModel.refreshAll(manual = true)
            },
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.isOnline) {
                    OfflineBanner(state.errorMessage ?: stringResource(R.string.offline_banner))
                }
                state.bannerMessage?.let { msg ->
                    DismissibleBanner(
                        text = pickBilingualMessage(lang, msg),
                        bg = StatusGreenSoft,
                        fg = StatusGreen,
                        onDismiss = { viewModel.clearBanner() }
                    )
                }
                if (state.isOnline) {
                    state.errorMessage?.let { err ->
                        DismissibleBanner(
                            text = pickBilingualMessage(lang, err),
                            bg = StatusRedSoft,
                            fg = StatusRed,
                            onDismiss = { viewModel.clearBanner() }
                        )
                    }
                }

                // Hero Sync Overview Card
                val (heroIcon, heroBg, heroFg, heroTitle) = when {
                    conflictCount > 0 -> HeroStyle(
                        Icons.Outlined.ErrorOutline,
                        StatusRedSoft,
                        StatusRed,
                        pickByLang(
                            lang,
                            "$conflictCount 条操作需要处理",
                            "Требует внимания: $conflictCount",
                            "$conflictCount items need attention"
                        )
                    )
                    pendingCount > 0 -> HeroStyle(
                        Icons.Outlined.CloudUpload,
                        BrandBlueSoft,
                        BrandBlue,
                        pickByLang(
                            lang,
                            "$pendingCount 条操作等待同步",
                            "Ожидает отправки: $pendingCount",
                            "$pendingCount items waiting to sync"
                        )
                    )
                    else -> HeroStyle(
                        Icons.Outlined.CloudDone,
                        StatusGreenSoft,
                        StatusGreen,
                        pickByLang(
                            lang,
                            "所有数据已同步",
                            "Все данные синхронизированы",
                            "All data is up to date"
                        )
                    )
                }

                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(heroBg, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = heroIcon,
                                    contentDescription = null,
                                    tint = heroFg,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = heroTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMain
                                )
                                Text(
                                    text = pickByLang(
                                        lang,
                                        "本地 Room SQLite 离线存储 · 联网自动幂等重传",
                                        "Локальное хранение Room SQLite · автоповтор при сети",
                                        "Stored in Room SQLite · idempotent retry online"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }

                        // Compact 3-Column KPI Strip
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PageBg,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SyncStatCell(
                                    value = "$pendingCount",
                                    label = pickByLang(lang, "待同步", "В очереди", "Pending"),
                                    color = if (pendingCount > 0) BrandBlue else TextMain,
                                    modifier = Modifier.weight(1f),
                                    onClick = { statusFilter = "pending"; showAllRecords = false }
                                )
                                Box(modifier = Modifier.width(1.dp).height(24.dp).background(CardBorder))
                                SyncStatCell(
                                    value = "$appliedCount",
                                    label = pickByLang(lang, "已同步", "Готово", "Synced"),
                                    color = StatusGreen,
                                    modifier = Modifier.weight(1f),
                                    onClick = { statusFilter = "applied"; showAllRecords = false }
                                )
                                Box(modifier = Modifier.width(1.dp).height(24.dp).background(CardBorder))
                                SyncStatCell(
                                    value = "$conflictCount",
                                    label = pickByLang(lang, "异常", "Ошибки", "Issues"),
                                    color = if (conflictCount > 0) StatusRed else TextMuted,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        statusFilter = if (conflictCount > 0) "conflict" else "all"
                                        showAllRecords = false
                                    }
                                )
                            }
                        }

                        // Primary CTA
                        Button(
                            onClick = { viewModel.syncNow() },
                            enabled = !state.isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = pickByLang(lang, "正在同步…", "Синхронизация…", "Syncing…"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (pendingCount > 0) {
                                        pickByLang(
                                            lang,
                                            "立即同步 ($pendingCount)",
                                            "Синхронизировать ($pendingCount)",
                                            "Sync Now ($pendingCount)"
                                        )
                                    } else {
                                        pickByLang(lang, "立即同步", "Синхронизировать", "Sync Now")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Secondary Subtle Actions Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (appliedCount > 0) {
                                OutlinedButton(
                                    onClick = { viewModel.clearSyncedHistory() },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = pickByLang(lang, "清理已同步", "Очистить готовые", "Clear Synced"),
                                        color = TextMain,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            TextButton(
                                onClick = { viewModel.enqueueDemoOfflineOp() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddCircleOutline,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = pickByLang(lang, "添加演示记录", "Тест-запись", "Add Demo Item"),
                                    color = BrandBlue,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Single-Row Pill Filter Bar (matches HomeScreen / ChatScreen)
                if (queue.isNotEmpty()) {
                    val filters = listOf(
                        "all" to pickByLang(lang, "全部 (${queue.size})", "Все (${queue.size})", "All (${queue.size})"),
                        "pending" to pickByLang(lang, "待同步 ($pendingCount)", "В очереди ($pendingCount)", "Pending ($pendingCount)"),
                        "applied" to pickByLang(lang, "已同步 ($appliedCount)", "Готово ($appliedCount)", "Synced ($appliedCount)")
                    ) + if (conflictCount > 0) {
                        listOf("conflict" to pickByLang(lang, "异常 ($conflictCount)", "Ошибки ($conflictCount)", "Issues ($conflictCount)"))
                    } else emptyList()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { (key, label) ->
                            val selected = effectiveFilter == key
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) BrandBlue else CardWhite,
                                border = if (selected) null else BorderStroke(1.dp, CardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        statusFilter = key
                                        showAllRecords = false
                                    }
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else TextMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Operation Cards
                if (visibleQueue.isEmpty()) {
                    CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDone,
                                contentDescription = null,
                                tint = StatusGreen,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (queue.isEmpty()) {
                                    pickByLang(
                                        lang,
                                        "离线队列为空",
                                        "Очередь синхронизации пуста",
                                        "Offline queue is empty"
                                    )
                                } else {
                                    pickByLang(
                                        lang,
                                        "当前筛选下暂无记录",
                                        "Нет записей по выбранному фильтру",
                                        "No records in this filter"
                                    )
                                },
                                color = TextMain,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = pickByLang(
                                    lang,
                                    "断网时发消息、改阶段或提交单证会自动进入此队列",
                                    "Офлайн-сообщения, этапы и документы автоматически попадут сюда",
                                    "Offline messages, stages and docs will queue here automatically"
                                ),
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                } else {
                    visibleQueue.forEach { op ->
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
                        val targetRef = localizeSyncTargetRef(op.orderNumber, state.threads, lang)
                        val baseSummary = localizeSyncSummary(op.summary, lang)
                        val shownSummary = if (!op.entity.equals("messages", ignoreCase = true)) {
                            state.dynamicTranslations["$lang|${baseSummary.trim()}"] ?: baseSummary
                        } else {
                            baseSummary
                        }
                        val timeLabel = formatLocalSyncTime(op.clientTsIso)

                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(badgeBg, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = entityIcon(op.entity),
                                        contentDescription = null,
                                        tint = badgeFg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = actionTitle,
                                            color = TextMain,
                                            fontWeight = FontWeight.Bold,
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
                                    if (targetRef.isNotBlank()) {
                                        Text(
                                            text = targetRef,
                                            color = BrandBlue,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (shownSummary.isNotBlank()) {
                                        Text(
                                            text = shownSummary,
                                            color = TextMain.copy(alpha = 0.85f),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (timeLabel.isNotBlank()) {
                                            "$timeLabel · ID ${op.operationUid.take(8)}"
                                        } else {
                                            "ID ${op.operationUid.take(8)}"
                                        },
                                        color = TextMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }

                    if (filteredQueue.size > 12) {
                        Surface(
                            onClick = { showAllRecords = !showAllRecords },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (showAllRecords) {
                                        pickByLang(lang, "收起历史记录 ▴", "Свернуть ▴", "Show less ▴")
                                    } else {
                                        pickByLang(
                                            lang,
                                            "展开其余 ${filteredQueue.size - 12} 条记录 ▾",
                                            "Показать ещё ${filteredQueue.size - 12} ▾",
                                            "Show ${filteredQueue.size - 12} more ▾"
                                        )
                                    },
                                    color = BrandBlue,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private data class HeroStyle(
    val icon: ImageVector,
    val bg: Color,
    val fg: Color,
    val title: String
)

@Composable
private fun DismissibleBanner(
    text: String,
    bg: Color,
    fg: Color,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDismiss)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SyncStatCell(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = color,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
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

private fun entityIcon(entity: String): ImageVector = when (entity.trim().lowercase()) {
    "messages", "message" -> Icons.Outlined.ChatBubbleOutline
    "requests", "request", "rfq", "offers", "offer" -> Icons.Outlined.RequestQuote
    "orders", "order", "order_stages", "stages", "stage" -> Icons.Outlined.Inventory2
    "shipments", "shipment", "tracking_events", "tracking" -> Icons.Outlined.LocalShipping
    "documents", "document" -> Icons.Outlined.Description
    "payments", "payment" -> Icons.Outlined.AccountBalanceWallet
    "barcodes", "scan" -> Icons.Outlined.QrCodeScanner
    "incidents", "incident" -> Icons.Outlined.ErrorOutline
    else -> Icons.Outlined.CloudSync
}

private fun formatLocalSyncTime(rawIso: String): String {
    val clean = rawIso.trim()
    if (clean.isEmpty()) return ""
    return runCatching {
        val instant = Instant.parse(clean)
        instant.atZone(ZoneId.systemDefault()).format(LOCAL_TIME_FMT)
    }.getOrElse {
        val norm = clean.replace("T", " ")
        if (norm.length >= 16 && norm[4] == '-') norm.substring(5, 16) else norm.take(16)
    }
}

private fun localizeSyncTargetRef(
    orderNumber: String,
    threads: List<MessageThreadDto>,
    lang: String
): String {
    val raw = orderNumber.trim()
    if (raw.isEmpty()) return ""
    if (raw.startsWith("THREAD-", ignoreCase = true)) {
        val tid = raw.substringAfter("-").toLongOrNull()
        val matchedOrderNo = tid?.let { id ->
            threads.firstOrNull { it.id == id }?.orderNumber?.takeIf { it.isNotBlank() }
        }
        return matchedOrderNo ?: pickByLang(
            lang,
            "会话 #${tid ?: raw}",
            "Чат #${tid ?: raw}",
            "Chat #${tid ?: raw}"
        )
    }
    if (raw.startsWith("OFFER-", ignoreCase = true)) {
        val oid = raw.substringAfter("-")
        return pickByLang(lang, "报价 #$oid", "Оферта #$oid", "Offer #$oid")
    }
    return raw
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

private fun localizeSyncStageName(code: String, lang: String): String = when (code.uppercase()) {
    "SPEC_SIGNED", "RFQ_CONFIRMED" -> pickByLang(lang, "规格确认与签约", "Спецификация подписана", "Specification Signed")
    "PRODUCTION" -> pickByLang(lang, "生产备货", "Производство", "Production")
    "PACKING", "PACKAGING" -> pickByLang(lang, "打包贴标", "Упаковка и маркировка", "Packing & Labeling")
    "DISPATCHED" -> pickByLang(lang, "批次发运", "Отгрузка партии", "Batch Dispatched")
    "CUSTOMS" -> pickByLang(lang, "口岸报关", "Таможенное оформление", "Customs Clearance")
    "DELIVERED" -> pickByLang(lang, "仓库签收", "Приёмка на складе", "Warehouse Delivery")
    "SETTLED" -> pickByLang(lang, "财务结算与归档", "Финансовый расчёт", "Settlement & Archive")
    else -> code
}

private fun localizeSyncSummary(raw: String, lang: String): String {
    val s = raw.trim()
    if (s.isEmpty()) return ""

    if (s.equals("Checkpoint scan at Zabaikalsk (offline queue test)", ignoreCase = true)) {
        return pickByLang(
            lang,
            "后贝加尔斯克口岸扫码核验（离线队列演示）",
            "Сканирование на КПП Забайкальск (тест очереди)",
            "Checkpoint scan at Zabaikalsk (demo test)"
        )
    }
    if (s.equals("Offline stage check", ignoreCase = true)) {
        return pickByLang(lang, "离线阶段核验", "Офлайн-отметка этапа", "Offline stage check")
    }

    REGEX_STAGE.matchEntire(s)?.let { m ->
        val stageName = localizeSyncStageName(m.groupValues[1], lang)
        return pickByLang(lang, "完成阶段：$stageName", "Завершён этап: $stageName", "Completed stage: $stageName")
    }
    REGEX_BARCODE.matchEntire(s)?.let { m ->
        val code = m.groupValues[1].trim()
        return pickByLang(lang, "扫码标识：$code", "Штрих-код: $code", "Barcode scan: $code")
    }
    REGEX_SUBMIT_PAY.matchEntire(s)?.let { m ->
        val pid = m.groupValues[1]
        val ref = m.groupValues[2].trim()
        return if (ref.isNotEmpty()) {
            pickByLang(lang, "提交付款单 #$pid（流水号 $ref）", "Отправлена оплата #$pid ($ref)", "Submitted payment #$pid ($ref)")
        } else {
            pickByLang(lang, "提交付款单 #$pid", "Отправлена оплата #$pid", "Submitted payment #$pid")
        }
    }
    REGEX_CONFIRM_PAY.matchEntire(s)?.let { m ->
        val pid = m.groupValues[1]
        val ref = m.groupValues[2].trim()
        return if (ref.isNotEmpty()) {
            pickByLang(lang, "确认收款 #$pid（流水号 $ref）", "Подтверждена оплата #$pid ($ref)", "Confirmed payment #$pid ($ref)")
        } else {
            pickByLang(lang, "确认收款 #$pid", "Подтверждена оплата #$pid", "Confirmed payment #$pid")
        }
    }
    REGEX_UPLOAD.matchEntire(s)?.let { m ->
        val file = m.groupValues[1].trim()
        val hash = m.groupValues[2].trim()
        return pickByLang(lang, "上传文件：$file（SHA-256 $hash）", "Файл: $file (SHA-256 $hash)", "Upload: $file (SHA-256 $hash)")
    }
    REGEX_ESIGN.matchEntire(s)?.let { m ->
        val hash = m.groupValues[1].trim()
        return pickByLang(lang, "63-ФЗ 电子签章：$hash", "ПЭП 63-ФЗ SHA-256: $hash", "63-FZ E-Sign SHA-256: $hash")
    }
    REGEX_RFQ.matchEntire(s)?.let { m ->
        val rest = localizeTrackingLocation(lang, m.groupValues[1].trim())
        return pickByLang(lang, "询价：$rest", "Запрос: $rest", "RFQ: $rest")
    }

    return localizeTrackingLocation(lang, s)
        .replace("Upload ", pickByLang(lang, "上传文件：", "Файл: ", "Upload "))
        .replace("E-Sign 63-FZ ", pickByLang(lang, "63-ФЗ 电子签章 ", "ПЭП 63-ФЗ ", "E-Sign 63-FZ "))
        .replace("RFQ: ", pickByLang(lang, "询价：", "Запрос: ", "RFQ: "))
}

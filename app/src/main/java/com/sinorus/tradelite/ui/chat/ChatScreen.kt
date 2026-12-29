package com.sinorus.tradelite.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueBorder
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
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
import com.sinorus.tradelite.core.localizePersonName
import com.sinorus.tradelite.core.localizedRole
import com.sinorus.tradelite.core.localizedStage
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.network.MessageDto
import com.sinorus.tradelite.core.network.MessageThreadDto
import com.sinorus.tradelite.core.network.OrderDto
import com.sinorus.tradelite.core.network.WsConnectionState
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.ui.TradeAppViewModel
import com.sinorus.tradelite.ui.TradeUiState
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    viewModel: TradeAppViewModel,
    onOpenOrder: (Long) -> Unit = {},
    onOpenDocs: (Long) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val wsState by viewModel.wsStateFlow.collectAsState()
    val lang by LocaleHelper.currentLang.collectAsState()
    val currentUserId = session?.userId ?: -1L
    val roleCode = session?.roleCode?.lowercase().orEmpty()

    var activeThreadId by remember { mutableStateOf<Long?>(null) }

    // Direct entry from OrderDetail, Documents, or Push Notification deep link
    LaunchedEffect(state.pendingChatOrderId, state.threads, state.orders) {
        val targetOrderId = state.pendingChatOrderId ?: return@LaunchedEffect
        val matched = state.threads.firstOrNull { it.order == targetOrderId }
            ?: state.orders.firstOrNull { it.id == targetOrderId }?.let { ord ->
                state.threads.firstOrNull { it.orderNumber == ord.number }
            }
        if (matched != null) {
            activeThreadId = matched.id
            viewModel.clearPendingChatOrder()
        } else if (state.threads.isEmpty() && !state.isLoading) {
            viewModel.refreshAll()
        }
    }

    val activeThread = remember(state.threads, activeThreadId) {
        activeThreadId?.let { id -> state.threads.firstOrNull { it.id == id } }
    }

    DisposableEffect(activeThread?.order) {
        viewModel.setActiveChatOrderId(activeThread?.order?.takeIf { it > 0L })
        onDispose {
            viewModel.setActiveChatOrderId(null)
        }
    }

    if (activeThread == null) {
        ChatInboxView(
            state = state,
            wsState = wsState,
            lang = lang,
            currentUserId = currentUserId,
            roleCode = roleCode,
            onRefresh = { viewModel.refreshAll(manual = true) },
            onMarkAllRead = { viewModel.markAllThreadsRead() },
            onOpenThread = {
                viewModel.clearPendingChatOrder()
                activeThreadId = it.id
            }
        )
    } else {
        ChatRoomView(
            viewModel = viewModel,
            state = state,
            thread = activeThread,
            wsState = wsState,
            lang = lang,
            currentUserId = currentUserId,
            roleCode = roleCode,
            onBack = {
                viewModel.clearPendingChatOrder()
                activeThreadId = null
            },
            onOpenOrder = onOpenOrder,
            onOpenDocs = onOpenDocs
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatInboxView(
    state: TradeUiState,
    wsState: WsConnectionState,
    lang: String,
    currentUserId: Long,
    roleCode: String,
    onRefresh: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenThread: (MessageThreadDto) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var unreadOnly by remember { mutableStateOf(false) }

    fun unreadCount(t: MessageThreadDto): Int {
        if (currentUserId <= 0L) return 0
        val wm = state.readWatermarks[t.id] ?: 0L
        return t.messages.count { it.sender != currentUserId && it.id > wm }
    }

    val totalUnread = state.threads.sumOf { unreadCount(it) }
    val unreadThreadCount = state.threads.count { unreadCount(it) > 0 }
    val q = searchQuery.trim().lowercase()

    val sortedThreads = remember(state.threads, state.orders, state.readWatermarks, currentUserId, q, unreadOnly) {
        state.threads
            .filter { t ->
                if (unreadOnly && unreadCount(t) == 0) return@filter false
                if (q.isEmpty()) return@filter true
                val ord = state.orders.firstOrNull { it.id == t.order || it.number == t.orderNumber }
                val lastMsg = t.messages.lastOrNull()
                (t.orderNumber ?: "").lowercase().contains(q) ||
                    t.subject.lowercase().contains(q) ||
                    (ord?.requestTitle ?: "").lowercase().contains(q) ||
                    (ord?.requestTitleTranslated ?: "").lowercase().contains(q) ||
                    (ord?.supplierCompanyCn ?: "").lowercase().contains(q) ||
                    (ord?.supplierCompanyRu ?: "").lowercase().contains(q) ||
                    (ord?.buyerCompanyCn ?: "").lowercase().contains(q) ||
                    (ord?.buyerCompanyRu ?: "").lowercase().contains(q) ||
                    (lastMsg?.bodyOriginal ?: "").lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<MessageThreadDto> { unreadCount(it) > 0 }
                    .thenByDescending { it.messages.lastOrNull()?.createdAt.orEmpty() }
                    .thenByDescending { it.messages.maxOfOrNull { m -> m.id } ?: 0L }
                    .thenByDescending { it.id }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
    ) {
        // Top Inbox Header
        Surface(
            color = CardWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = pickByLang(lang, "消息", "Сообщения", "Messages"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextMain
                        )
                        val (pillBg, pillFg, pillText) = when {
                            !state.isOnline -> Triple(
                                StatusAmberSoft,
                                StatusAmber,
                                pickByLang(lang, "离线", "Офлайн", "Offline")
                            )
                            wsState == WsConnectionState.CONNECTED -> Triple(
                                StatusGreenSoft,
                                StatusGreen,
                                pickByLang(lang, "实时", "Онлайн", "Live")
                            )
                            else -> Triple(
                                BrandBlueSoft,
                                BrandBlue,
                                pickByLang(lang, "在线", "В сети", "Online")
                            )
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = pillBg) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(pillFg, CircleShape)
                                )
                                Text(
                                    text = pillText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillFg
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (totalUnread > 0) {
                            IconButton(
                                onClick = onMarkAllRead,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DoneAll,
                                    contentDescription = pickByLang(lang, "全部已读", "Прочитать все", "Mark all read"),
                                    tint = BrandBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh",
                                tint = BrandBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            pickByLang(
                                lang,
                                "搜索订单号、商品、企业或聊天内容...",
                                "Поиск по заказу, товару, компании...",
                                "Search order, product, company or message..."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PageBg,
                        unfocusedContainerColor = PageBg,
                        unfocusedBorderColor = CardBorder,
                        focusedBorderColor = BrandBlue
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Filter Pills: All / Unread
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !unreadOnly,
                        onClick = { unreadOnly = false },
                        label = {
                            Text(
                                pickByLang(
                                    lang,
                                    "全部 (${state.threads.size})",
                                    "Все (${state.threads.size})",
                                    "All (${state.threads.size})"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandBlueSoft,
                            selectedLabelColor = BrandBlue
                        )
                    )
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { unreadOnly = true },
                        label = {
                            Text(
                                pickByLang(
                                    lang,
                                    "未读 ($unreadThreadCount)",
                                    "Непрочит. ($unreadThreadCount)",
                                    "Unread ($unreadThreadCount)"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (totalUnread > 0) StatusRedSoft else BrandBlueSoft,
                            selectedLabelColor = if (totalUnread > 0) StatusRed else BrandBlue
                        )
                    )
                    if (totalUnread > 0) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = pickByLang(
                                lang,
                                "共 $totalUnread 条未读",
                                "$totalUnread нов. сообщ.",
                                "$totalUnread unread"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Conversation List with Pull-to-Refresh
        PullToRefreshBox(
            isRefreshing = state.isManualRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (sortedThreads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = null,
                            tint = BrandBlue.copy(alpha = 0.45f),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = when {
                                unreadOnly -> pickByLang(lang, "已全部读完，暂无未读会话", "Все сообщения прочитаны", "All caught up — no unread threads")
                                q.isNotEmpty() -> pickByLang(lang, "未找到匹配的会话", "Диалоги не найдены", "No matching conversations")
                                else -> stringResource(R.string.chat_empty_hint)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = TextMain,
                            textAlign = TextAlign.Center
                        )
                        if (!unreadOnly && q.isEmpty()) {
                            Text(
                                text = pickByLang(
                                    lang,
                                    "订单确认后将自动生成中俄双语交易会话",
                                    "Двуязычный чат создаётся автоматически для каждого заказа",
                                    "Bilingual deal chats are created automatically for each order"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(sortedThreads, key = { idx, item -> "${item.id}_$idx" }) { _, item ->
                        val ord = state.orders.firstOrNull { it.id == item.order || it.number == item.orderNumber }
                        val unread = unreadCount(item)
                        ConversationRowCard(
                            thread = item,
                            order = ord,
                            unread = unread,
                            lang = lang,
                            roleCode = roleCode,
                            onClick = { onOpenThread(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRowCard(
    thread: MessageThreadDto,
    order: OrderDto?,
    unread: Int,
    lang: String,
    roleCode: String,
    onClick: () -> Unit
) {
    val orderCode = thread.orderNumber?.takeIf { it.isNotBlank() }
        ?: thread.subject.substringAfterLast(" ")
        ?: pickByLang(lang, "双语会话", "Чат", "Chat")
    val product = order?.let {
        pickTranslatedTitle(lang, it.requestTitle, it.requestTitleTranslated, "")
    }.orEmpty()
    val counterparty = order?.let {
        if (roleCode == "supplier") pickByLang(lang, it.buyerCompanyCn, it.buyerCompanyRu, "")
        else pickByLang(lang, it.supplierCompanyCn, it.supplierCompanyRu, "")
    }.orEmpty()
    val subtitle = listOf(product, counterparty).filter { it.isNotBlank() }.joinToString(" · ")
    val avatarChar = (counterparty.ifBlank { product.ifBlank { orderCode } })
        .trim()
        .firstOrNull()
        ?.uppercaseChar()
        ?.toString() ?: "S"

    val lastMsg = thread.messages.lastOrNull()
    val lastTime = formatChatTime(lastMsg?.createdAt)
    val lastPreview = if (lastMsg != null) {
        val sender = lastMsg.senderName?.takeIf { it.isNotBlank() }?.let { localizePersonName(lang, it) }
        val text = lastMsg.bodyOriginal.trim().replace("\n", " ")
        if (!sender.isNullOrBlank()) "$sender: $text" else text
    } else {
        pickByLang(lang, "暂无消息，点击开始双语沟通", "Сообщений пока нет", "No messages yet")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, if (unread > 0) BrandBlueBorder else CardBorder),
        shadowElevation = if (unread > 0) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar with floating unread count badge
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.BottomStart)
                        .background(if (unread > 0) BrandBlue else BrandBlueSoft, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarChar,
                        color = if (unread > 0) Color.White else BrandBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                if (unread > 0) {
                    Surface(
                        shape = CircleShape,
                        color = StatusRed,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .heightIn(min = 18.dp)
                    ) {
                        Text(
                            text = if (unread > 99) "99+" else "$unread",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = orderCode,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (order != null) {
                        PillBadge(
                            text = localizedStatus(order.status),
                            bg = when (order.status.lowercase()) {
                                "completed", "delivered" -> StatusGreenSoft
                                "disputed", "cancelled" -> StatusRedSoft
                                else -> BrandBlueSoft
                            },
                            fg = when (order.status.lowercase()) {
                                "completed", "delivered" -> StatusGreen
                                "disputed", "cancelled" -> StatusRed
                                else -> BrandBlue
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (lastTime.isNotEmpty()) {
                        Text(
                            text = lastTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unread > 0) BrandBlue else TextMuted,
                            fontWeight = if (unread > 0) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = lastPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unread > 0) TextMain else TextMuted,
                        fontWeight = if (unread > 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (thread.messages.isNotEmpty()) {
                        Text(
                            text = "${thread.messages.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRoomView(
    viewModel: TradeAppViewModel,
    state: TradeUiState,
    thread: MessageThreadDto,
    wsState: WsConnectionState,
    lang: String,
    currentUserId: Long,
    roleCode: String,
    onBack: () -> Unit,
    onOpenOrder: (Long) -> Unit,
    onOpenDocs: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var showTranslations by remember { mutableStateOf(true) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }

    val linkedOrder = remember(state.orders, thread) {
        state.orders.firstOrNull { it.id == thread.order || it.number == thread.orderNumber }
    }
    val msgs = thread.messages
    val reversedMsgs = remember(msgs) { msgs.asReversed() }
    val activeMaxMsgId = remember(msgs) { msgs.maxOfOrNull { it.id } ?: 0L }
    val listState = rememberLazyListState()
    val showScrollToBottom by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }

    LaunchedEffect(thread.id) {
        if (reversedMsgs.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(thread.id, thread.order, thread.orderNumber, activeMaxMsgId) {
        viewModel.clearOrderNotifications(thread.order.takeIf { it > 0L }, thread.orderNumber)
        if (activeMaxMsgId > 0L) {
            viewModel.markThreadRead(thread.id, activeMaxMsgId)
        }
    }

    LaunchedEffect(reversedMsgs.firstOrNull()?.id) {
        if (reversedMsgs.isNotEmpty() && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(thread.id, msgs, showTranslations) {
        if (showTranslations && msgs.isNotEmpty()) {
            viewModel.ensureMessageTranslations(msgs)
        }
    }

    val orderCode = thread.orderNumber?.takeIf { it.isNotBlank() }
        ?: thread.subject.substringAfterLast(" ")
        ?: pickByLang(lang, "双语会话", "Двуязычный чат", "Deal Chat")

    val contextSubtitle = remember(linkedOrder, roleCode, lang) {
        if (linkedOrder != null) {
            val product = pickTranslatedTitle(lang, linkedOrder.requestTitle, linkedOrder.requestTitleTranslated, "")
            val counterparty = if (roleCode == "supplier") {
                pickByLang(lang, linkedOrder.buyerCompanyCn, linkedOrder.buyerCompanyRu, "")
            } else {
                pickByLang(lang, linkedOrder.supplierCompanyCn, linkedOrder.supplierCompanyRu, "")
            }
            listOf(product, counterparty).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { pickByLang(lang, "双语自动翻译 · RU↔ZH", "Автоперевод · RU↔ZH", "Auto-Translate · RU↔ZH") }
        } else {
            pickByLang(lang, "双语自动翻译 · RU↔ZH", "Автоперевод · RU↔ZH", "Auto-Translate · RU↔ZH")
        }
    }

    val quickPhrases = remember(lang, roleCode) { roleQuickPhrases(roleCode, lang) }

    val draftDirectionBadge = remember(draft.text, lang) {
        val t = draft.text.trim()
        if (t.isEmpty()) null
        else {
            val hasCjk = t.any { it.code in 0x4E00..0x9FFF }
            val hasCyrillic = t.any { it.code in 0x0400..0x04FF }
            when {
                hasCjk -> "中→俄"
                hasCyrillic -> "俄→中"
                else -> if (lang == "zh") "EN→中" else "EN→RU"
            }
        }
    }

    val copyMessage: (MessageDto) -> Unit = { msg ->
        val tr = resolveDisplayTranslation(msg, state.clientTranslations[msg.id])
        val content = if (!tr.isNullOrBlank()) "${msg.bodyOriginal}\n$tr" else msg.bodyOriginal
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("SinoRus TradeLite", content))
        viewModel.showToastBanner(
            pickByLang(lang, "已复制消息内容", "Сообщение скопировано", "Message copied")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
            .imePadding()
    ) {
        // Unified Room Top Bar with Back Button
        Surface(
            color = CardWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextMain
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = orderCode,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        when {
                                            !state.isOnline -> StatusAmber
                                            wsState == WsConnectionState.CONNECTED -> StatusGreen
                                            else -> BrandBlue
                                        },
                                        CircleShape
                                    )
                            )
                        }
                        Text(
                            text = contextSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (showTranslations) BrandBlueSoft else PageBg,
                            border = BorderStroke(1.dp, if (showTranslations) BrandBlueBorder else CardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showTranslations = !showTranslations }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Translate,
                                    contentDescription = null,
                                    tint = if (showTranslations) BrandBlue else TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = pickByLang(
                                        lang,
                                        if (showTranslations) "译文开" else "译文关",
                                        if (showTranslations) "Перевод" else "Скрыт",
                                        if (showTranslations) "Trans" else "OFF"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showTranslations) BrandBlue else TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.refreshAll() },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh",
                                tint = BrandBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Order Context Strip (1-tap jump to Order Detail & Documents)
                if (linkedOrder != null) {
                    val doneCount = linkedOrder.stages.count { it.status == "completed" }
                    val totalCount = linkedOrder.stages.size
                    val nextStage = linkedOrder.stages.firstOrNull { it.status != "completed" }
                    HorizontalDivider(color = CardBorder.copy(alpha = 0.55f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PageBg.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillBadge(
                            text = localizedStatus(linkedOrder.status),
                            bg = when (linkedOrder.status.lowercase()) {
                                "completed", "delivered" -> StatusGreenSoft
                                "disputed", "cancelled" -> StatusRedSoft
                                else -> BrandBlueSoft
                            },
                            fg = when (linkedOrder.status.lowercase()) {
                                "completed", "delivered" -> StatusGreen
                                "disputed", "cancelled" -> StatusRed
                                else -> BrandBlue
                            }
                        )
                        val stageSummary = if (totalCount > 0) {
                            val stageName = nextStage?.let { localizedStage(it.stageCode) }
                                ?: pickByLang(lang, "已全部完成", "Завершено", "All done")
                            "$doneCount/$totalCount · $stageName"
                        } else {
                            ""
                        }
                        Text(
                            text = stageSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenOrder(linkedOrder.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = pickByLang(lang, "订单", "Заказ", "Order"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = BrandBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenDocs(linkedOrder.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = pickByLang(lang, "单证", "Док.", "Docs"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = BrandBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transient feedback banner (e.g., copied message toast)
        AnimatedVisibility(visible = !state.bannerMessage.isNullOrBlank()) {
            Surface(
                color = StatusGreenSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.clearBanner() }
            ) {
                Text(
                    text = state.bannerMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusGreen,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Message Stream + Floating Scroll-to-Bottom Pill
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (msgs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = null,
                            tint = BrandBlue.copy(alpha = 0.45f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_empty_hint),
                            color = TextMain,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = pickByLang(
                                lang,
                                "发送中文或俄文消息后将自动双语互译",
                                "Сообщения RU и ZH переводятся автоматически",
                                "Messages in RU or ZH are auto-translated"
                            ),
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(reversedMsgs, key = { idx, m -> "${m.id}_$idx" }) { idx, msg ->
                        val isMine = currentUserId > 0 && msg.sender == currentUserId
                        val msgDate = extractChatDate(msg.createdAt)
                        val olderDate = extractChatDate(reversedMsgs.getOrNull(idx + 1)?.createdAt)
                        val showDateHeader = msgDate.isNotEmpty() && msgDate != olderDate

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showDateHeader) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = CardBorder.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = msgDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            ChatBubbleItem(
                                msg = msg,
                                isMine = isMine,
                                lang = lang,
                                showTranslation = showTranslations,
                                clientTranslation = state.clientTranslations[msg.id],
                                onLongPressCopy = { copyMessage(msg) }
                            )
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottom,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, BrandBlueBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pickByLang(lang, "回到底部", "Вниз", "Latest"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBlue
                        )
                    }
                }
            }
        }

        // Bottom Composer Area
        Surface(
            color = CardWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (draftDirectionBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandBlue,
                            modifier = Modifier.padding(end = 2.dp)
                        ) {
                            Text(
                                text = draftDirectionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    quickPhrases.forEach { phrase ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandBlueSoft.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, BrandBlueBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    draft = TextFieldValue(text = phrase, selection = TextRange(phrase.length))
                                }
                        ) {
                            Text(
                                text = phrase,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandBlue,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_input_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PageBg,
                            unfocusedContainerColor = PageBg,
                            unfocusedBorderColor = CardBorder,
                            focusedBorderColor = BrandBlue
                        ),
                        maxLines = 3
                    )
                    val sendEnabled = draft.text.isNotBlank() && !state.isLoading
                    Surface(
                        shape = CircleShape,
                        color = if (sendEnabled) BrandBlue else CardBorder,
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = sendEnabled) {
                                val text = draft.text.trim()
                                if (text.isNotEmpty()) {
                                    val hasCjk = text.any { it.code in 0x4E00..0x9FFF }
                                    val hasCyrillic = text.any { it.code in 0x0400..0x04FF }
                                    val (srcLang, dstLang) = when {
                                        hasCjk -> "zh-CN" to "ru-RU"
                                        hasCyrillic -> "ru-RU" to "zh-CN"
                                        else -> "en" to (if (lang == "zh") "zh-CN" else "ru-RU")
                                    }
                                    draft = TextFieldValue("")
                                    focusManager.clearFocus()
                                    viewModel.sendMessage(
                                        threadId = thread.id,
                                        text = text,
                                        srcLang = srcLang,
                                        dstLang = dstLang
                                    )
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.chat_send_btn),
                                tint = if (sendEnabled) Color.White else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubbleItem(
    msg: MessageDto,
    isMine: Boolean,
    lang: String,
    showTranslation: Boolean,
    clientTranslation: String? = null,
    onLongPressCopy: () -> Unit = {}
) {
    val senderLabel = localizePersonName(lang, msg.senderName?.takeIf { it.isNotBlank() } ?: "User #${msg.sender}")
    val timeLabel = formatChatClockOnly(msg.createdAt)
    val transLabel = pickByLang(lang, "译文", "Перевод", "Trans")
    val displayTranslation = if (showTranslation) resolveDisplayTranslation(msg, clientTranslation) else null
    val hasTranslation = !displayTranslation.isNullOrBlank()
    val rawServerTr = msg.bodyTranslated?.trim().orEmpty()
    val awaitingTranslation = showTranslation && !hasTranslation && msg.bodyOriginal.isNotBlank() && (
        rawServerTr.isEmpty() || rawServerTr.equals(msg.bodyOriginal.trim(), ignoreCase = true) || rawServerTr.startsWith("[Auto ")
        )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isMine) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(BrandBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = senderLabel.trim().firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 290.dp),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                if (!isMine) {
                    Text(
                        text = senderLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!msg.senderRole.isNullOrBlank()) {
                        val roleChip = localizedRole(msg.senderRole).replace(Regex("^R\\d+\\s+"), "")
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = BrandBlueSoft
                        ) {
                            Text(
                                text = roleChip,
                                fontSize = 9.sp,
                                color = BrandBlue,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (timeLabel.isNotEmpty()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isMine) 16.dp else 4.dp,
                    topEnd = if (isMine) 4.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                color = if (isMine) BrandBlue else CardWhite,
                border = if (isMine) null else BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = if (isMine) 16.dp else 4.dp,
                            topEnd = if (isMine) 4.dp else 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        )
                    )
                    .combinedClickable(
                        onClick = {},
                        onLongClick = onLongPressCopy
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = msg.bodyOriginal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMine) Color.White else TextMain
                    )
                    if (hasTranslation) {
                        HorizontalDivider(
                            color = if (isMine) Color.White.copy(alpha = 0.25f) else CardBorder
                        )
                        Text(
                            text = "$transLabel · $displayTranslation",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isMine) Color.White.copy(alpha = 0.9f) else TextMuted
                        )
                    } else if (awaitingTranslation) {
                        HorizontalDivider(
                            color = if (isMine) Color.White.copy(alpha = 0.18f) else CardBorder.copy(alpha = 0.7f)
                        )
                        Text(
                            text = pickByLang(lang, "译文 · 翻译中…", "Перевод · выполняю…", "Translating…"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) Color.White.copy(alpha = 0.72f) else TextMuted.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

private val LOCAL_PHRASE_FALLBACK = mapOf(
    "货物已装车发运" to "Груз загружен и отгружен",
    "货物已打包发运" to "Груз упакован и отгружен",
    "请核对商业发票和装箱单" to "Проверьте инвойс и упаковочный лист",
    "请补传商业发票和装箱单" to "Просим загрузить инвойс и упаковочный лист",
    "请确认当前发运进度" to "Уточните статус отгрузки, пожалуйста",
    "付款水单已提交，请查账确认" to "Платёжное поручение отправлено, просим проверить",
    "货物已签收无误" to "Груз получен, претензий нет",
    "货已到达口岸，正在清关" to "Груз на границе, идёт таможня",
    "已收到款项，感谢合作" to "Оплата получена, спасибо",
    "单证已核验通过" to "Документы проверены и приняты",
    "请补传缺失的必传单证" to "Просим догрузить недостающие документы",
    "口岸清关已放行" to "Таможенное оформление завершено",
    "Груз загружен и отгружен" to "货物已装车发运",
    "Груз упакован и отгружен" to "货物已打包发运",
    "Проверьте инвойс и упаковочный лист" to "请核对商业发票和装箱单",
    "Просим загрузить инвойс и упаковочный лист" to "请补传商业发票和装箱单",
    "Уточните статус отгрузки, пожалуйста" to "请确认当前发运进度",
    "Платёжное поручение отправлено, просим проверить" to "付款水单已提交，请查账确认",
    "Груз получен, претензий нет" to "货物已签收无误",
    "Груз на границе, идёт таможня" to "货已到达口岸，正在清关",
    "Оплата получена, спасибо" to "已收到款项，感谢合作"
)

private fun resolveDisplayTranslation(msg: MessageDto, clientTranslation: String? = null): String? {
    val raw = msg.bodyTranslated?.trim().orEmpty()
    val orig = msg.bodyOriginal.trim()
    if (raw.isNotEmpty() && !raw.equals(orig, ignoreCase = true) && !raw.startsWith("[Auto ")) {
        return raw
    }
    if (!clientTranslation.isNullOrBlank() && !clientTranslation.equals(orig, ignoreCase = true)) {
        return clientTranslation
    }
    return LOCAL_PHRASE_FALLBACK[orig]
}

private fun roleQuickPhrases(roleCode: String, lang: String): List<String> = when (roleCode) {
    "buyer" -> when (lang) {
        "zh" -> listOf(
            "请补传商业发票和装箱单",
            "请确认当前发运进度",
            "付款水单已提交，请查账确认",
            "货物已签收无误"
        )
        "ru" -> listOf(
            "Просим загрузить инвойс и упаковочный лист",
            "Уточните статус отгрузки, пожалуйста",
            "Платёжное поручение отправлено, просим проверить",
            "Груз получен, претензий нет"
        )
        else -> listOf(
            "Please upload invoice & packing list",
            "Please confirm shipment progress",
            "Payment slip submitted, please verify",
            "Cargo received in good condition"
        )
    }
    "customs" -> when (lang) {
        "zh" -> listOf(
            "请补传缺失的必传单证",
            "单证已核验通过",
            "口岸清关已放行"
        )
        "ru" -> listOf(
            "Просим догрузить недостающие документы",
            "Документы проверены и приняты",
            "Таможенное оформление завершено"
        )
        else -> listOf(
            "Please upload missing required docs",
            "Documents verified and approved",
            "Customs clearance completed"
        )
    }
    "finance" -> when (lang) {
        "zh" -> listOf(
            "请发送银行付款水单（SWIFT/CNAPS）以便财务核销。",
            "已收到款项，感谢合作"
        )
        "ru" -> listOf(
            "Просим направить платёжное поручение (SWIFT/CNAPS) для сверки оплаты.",
            "Оплата получена, спасибо"
        )
        else -> listOf(
            "Please send bank payment slip (SWIFT/CNAPS)",
            "Payment received, thank you"
        )
    }
    "logistics" -> when (lang) {
        "zh" -> listOf(
            "货物已装车发运",
            "货已到达口岸，正在清关",
            "运单号及发运状态已更新"
        )
        "ru" -> listOf(
            "Груз загружен и отгружен",
            "Груз на границе, идёт таможня",
            "Трек-номер и этап отгрузки обновлены"
        )
        else -> listOf(
            "Shipment dispatched",
            "Arrived at customs border",
            "Tracking number & stage updated"
        )
    }
    else -> when (lang) {
        "zh" -> listOf(
            "货物已装车发运",
            "请核对商业发票和装箱单",
            "缺失单证已补传，请查收",
            "已收到款项，感谢合作"
        )
        "ru" -> listOf(
            "Груз упакован и отгружен",
            "Проверьте инвойс и упаковочный лист",
            "Недостающие документы загружены",
            "Оплата получена, спасибо"
        )
        else -> listOf(
            "Shipment dispatched",
            "Please check invoice & packing list",
            "Missing documents uploaded",
            "Payment received, thank you"
        )
    }
}

private fun extractChatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val tIdx = iso.indexOf('T')
    return if (tIdx >= 10) iso.substring(5, tIdx) else ""
}

private fun formatChatClockOnly(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val tIdx = iso.indexOf('T')
    if (tIdx < 0 || iso.length < tIdx + 6) return iso.take(5)
    return iso.substring(tIdx + 1, tIdx + 6)
}

private fun formatChatTime(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val tIdx = iso.indexOf('T')
    if (tIdx < 0 || iso.length < tIdx + 6) return iso.take(16)
    val datePart = iso.substring(5, tIdx).takeIf { iso.length >= 10 } ?: ""
    val timePart = iso.substring(tIdx + 1, tIdx + 6)
    return if (datePart.isNotEmpty()) "$datePart $timePart" else timePart
}

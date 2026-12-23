package com.sinorus.tradelite.ui.chat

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PageBg
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.network.MessageDto
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun ChatScreen(viewModel: TradeAppViewModel) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val lang by LocaleHelper.currentLang.collectAsState()
    val currentUserId = session?.userId ?: -1L
    val roleCode = session?.roleCode?.lowercase().orEmpty()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedThreadId by remember { mutableStateOf<Long?>(null) }
    var threadMenuExpanded by remember { mutableStateOf(false) }
    var showTranslations by remember { mutableStateOf(true) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }

    val preferredOrderId = state.selectedDocOrderId ?: state.selectedOrderId
    val thread = remember(state.threads, selectedThreadId, preferredOrderId) {
        state.threads.firstOrNull { it.id == selectedThreadId }
            ?: preferredOrderId?.let { oid -> state.threads.firstOrNull { it.order == oid } }
            ?: state.threads.firstOrNull()
    }
    val msgs = thread?.messages.orEmpty()
    val listState = rememberLazyListState()

    LaunchedEffect(thread?.id, msgs.size) {
        if (msgs.isNotEmpty()) {
            listState.animateScrollToItem(msgs.lastIndex)
        }
    }

    val orderCode = thread?.orderNumber?.takeIf { it.isNotBlank() }
        ?: thread?.subject?.substringAfterLast(" ")
        ?: "—"

    // Role-scoped quick phrases (RBAC-aligned with FM8 / UC-11)
    val quickPhrases = remember(lang, roleCode) {
        roleQuickPhrases(roleCode, lang)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
    ) {
        // Top Product Header
        Surface(
            color = CardWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pickByLang(lang, "双语交易会话", "Двуязычный чат", "Bilingual Deal Chat"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pickByLang(lang, "订单 $orderCode · RU↔ZH", "Заказ $orderCode · RU↔ZH", "Order $orderCode · RU↔ZH"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (showTranslations) BrandBlueSoft else PageBg,
                            border = BorderStroke(1.dp, if (showTranslations) BrandBlue.copy(alpha = 0.25f) else CardBorder),
                            modifier = Modifier.clickable { showTranslations = !showTranslations }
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
                                        if (showTranslations) "Trans ON" else "Trans OFF"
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
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Multi-order thread dropdown switcher (only when 2+ threads exist)
                if (state.threads.size > 1) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PageBg,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { threadMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pickByLang(
                                        lang,
                                        "当前会话：$orderCode（${msgs.size} 条消息）",
                                        "Диалог: $orderCode (${msgs.size} сообщ.)",
                                        "Thread: $orderCode (${msgs.size} msgs)"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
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
                        DropdownMenu(
                            expanded = threadMenuExpanded,
                            onDismissRequest = { threadMenuExpanded = false }
                        ) {
                            state.threads.forEach { item ->
                                val itemCode = item.orderNumber?.takeIf { it.isNotBlank() } ?: item.subject
                                val isCurrent = item.id == thread?.id
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "$itemCode (${item.messages.size})",
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isCurrent) BrandBlue else TextMain
                                            )
                                            if (isCurrent) {
                                                PillBadge(stringResource(R.string.org_current_badge), StatusGreenSoft, StatusGreen)
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedThreadId = item.id
                                        threadMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Message Stream (Left/Right IM Bubbles)
        if (msgs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.chat_empty_hint),
                        modifier = Modifier.padding(16.dp),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(msgs, key = { it.id }) { msg ->
                    val isMine = currentUserId > 0 && msg.sender == currentUserId
                    ChatBubbleItem(
                        msg = msg,
                        isMine = isMine,
                        lang = lang,
                        showTranslation = showTranslations
                    )
                }
            }
        }

        // Bottom Composer Area (Quick Phrases + Rounded Input + Send)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPhrases.forEach { phrase ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PageBg,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.clickable {
                                draft = TextFieldValue(text = phrase, selection = TextRange(phrase.length))
                            }
                        ) {
                            Text(
                                text = phrase,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMain,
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
                        maxLines = 3
                    )
                    Button(
                        enabled = draft.text.isNotBlank() && !state.isLoading && thread != null,
                        onClick = {
                            val text = draft.text.trim()
                            if (text.isNotEmpty() && thread != null) {
                                val hasCjk = text.any { it.code in 0x4E00..0x9FFF }
                                draft = TextFieldValue("")
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                viewModel.sendMessage(
                                    threadId = thread.id,
                                    text = text,
                                    srcLang = if (hasCjk) "zh-CN" else "ru-RU",
                                    dstLang = if (hasCjk) "ru-RU" else "zh-CN"
                                )
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.chat_send_btn),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    msg: MessageDto,
    isMine: Boolean,
    lang: String,
    showTranslation: Boolean
) {
    val senderLabel = msg.senderName?.takeIf { it.isNotBlank() } ?: "User #${msg.sender}"
    val timeLabel = formatChatTime(msg.createdAt)
    val transLabel = pickByLang(lang, "译文", "Перевод", "Trans")
    val displayTranslation = if (showTranslation) resolveDisplayTranslation(msg) else null
    val hasTranslation = !displayTranslation.isNullOrBlank()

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
                    text = senderLabel.first().uppercase(),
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                border = if (isMine) null else BorderStroke(1.dp, CardBorder)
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

private fun resolveDisplayTranslation(msg: MessageDto): String? {
    val raw = msg.bodyTranslated?.trim().orEmpty()
    val orig = msg.bodyOriginal.trim()
    if (raw.isEmpty() || raw == orig) return LOCAL_PHRASE_FALLBACK[orig]
    if (raw.startsWith("[Auto ")) {
        // Hide raw backend debug fallback prefix and substitute built-in glossary if available
        return LOCAL_PHRASE_FALLBACK[orig]
    }
    return raw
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

private fun formatChatTime(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val tIdx = iso.indexOf('T')
    if (tIdx < 0 || iso.length < tIdx + 6) return iso.take(16)
    val datePart = iso.substring(5, tIdx).takeIf { iso.length >= 10 } ?: ""
    val timePart = iso.substring(tIdx + 1, tIdx + 6)
    return if (datePart.isNotEmpty()) "$datePart $timePart" else timePart
}

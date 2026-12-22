package com.sinorus.tradelite.ui.rfq

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.sinorus.tradelite.core.localizedIncotermsChip
import com.sinorus.tradelite.core.localizedIncotermsHint
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PageBg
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
import com.sinorus.tradelite.core.network.FxRatesDto
import com.sinorus.tradelite.ui.TradeAppViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private fun formatMoney(value: Double, decimals: Int = 2): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    nf.minimumFractionDigits = decimals
    nf.maximumFractionDigits = decimals
    return nf.format(value)
}

private fun formatApproxConversion(lang: String, amount: Double, currency: String, fx: FxRatesDto): String? {
    val upper = currency.uppercase(Locale.US)
    val nfInt = NumberFormat.getIntegerInstance(Locale.US)
    val cnyRub = fx.cnyToRub.takeIf { it > 0.0 } ?: 13.20
    val usdCny = fx.usdToCny.takeIf { it > 0.0 } ?: 7.20
    val usdRub = fx.usdToRub.takeIf { it > 0.0 } ?: 95.04
    val rateStr = String.format(Locale.US, "%.2f", cnyRub)
    val srcTag = if (fx.isLive) {
        val label = if (fx.source.equals("CBR", ignoreCase = true)) {
            pickByLang(lang, "实时·俄央行", "ЦБ РФ", "CBR live")
        } else {
            pickByLang(lang, "实时·${fx.source}", "${fx.source}", "${fx.source} live")
        }
        pickByLang(lang, "$label 1 CNY = $rateStr RUB", "$label 1 CNY = $rateStr ₽", "$label 1 CNY = $rateStr RUB")
    } else {
        pickByLang(lang, "参考汇率 1 CNY ≈ $rateStr RUB", "курс ~$rateStr ₽/CNY", "est. 1 CNY ≈ $rateStr RUB")
    }
    return when (upper) {
        "CNY" -> {
            val rub = nfInt.format((amount * cnyRub).roundToLong())
            pickByLang(lang, "≈ $rub RUB · $srcTag", "≈ $rub ₽ · $srcTag", "≈ $rub RUB · $srcTag")
        }
        "RUB" -> {
            val cny = nfInt.format((amount / cnyRub).roundToLong())
            pickByLang(lang, "≈ ¥$cny CNY · $srcTag", "≈ ¥$cny CNY · $srcTag", "≈ ¥$cny CNY · $srcTag")
        }
        "USD" -> {
            val cny = nfInt.format((amount * usdCny).roundToLong())
            val rub = nfInt.format((amount * usdRub).roundToLong())
            pickByLang(lang, "≈ ¥$cny / $rub RUB · $srcTag", "≈ ¥$cny / $rub ₽ · $srcTag", "≈ ¥$cny / $rub RUB · $srcTag")
        }
        else -> null
    }
}

@Composable
fun OfferCompareScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onConfirmOffer: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val roleCode = session?.roleCode ?: "buyer"
    val isSupplier = roleCode == "supplier"

    // FR-012: Filter RFQs by status, counterparty/number, or date (collapsed by default so offers stay above the fold)
    var showRfqPicker by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    // FR-014: Sort offers by price or lead time
    var sortMode by remember { mutableStateOf("price") }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    val filteredRequests = state.requests.filter { req ->
        val matchesStatus = statusFilter == "all" || req.status.equals(statusFilter, ignoreCase = true)
        val q = filterQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            req.number.lowercase().contains(q) ||
            req.title.lowercase().contains(q) ||
            (req.titleTranslated ?: "").lowercase().contains(q) ||
            (req.companyNameCn ?: "").lowercase().contains(q) ||
            (req.companyNameRu ?: "").lowercase().contains(q) ||
            (req.deadline ?: "").lowercase().contains(q) ||
            (req.createdAt ?: "").lowercase().contains(q)
        matchesStatus && matchesQuery
    }

    val activeReq = filteredRequests.firstOrNull { it.id == state.activeRequestId }
        ?: state.requests.firstOrNull { it.id == state.activeRequestId }
        ?: filteredRequests.firstOrNull()
    val activeReqId = activeReq?.id
    val isRfqConfirmed = activeReq?.status.equals("confirmed", ignoreCase = true)

    // FR-012 (UC-02): Supplier offer submission fields synced to selected RFQ
    var offerPrice by remember(activeReqId) { mutableStateOf(activeReq?.targetPrice?.takeIf { it.isNotBlank() } ?: "80000.00") }
    var offerCurrency by remember(activeReqId) { mutableStateOf(activeReq?.currency?.takeIf { it.isNotBlank() } ?: "CNY") }
    var offerMoq by remember(activeReqId) { mutableStateOf(formatQtyDisplay(activeReq?.qtyMin ?: activeReq?.qty).ifEmpty { "500" }) }
    var offerLeadDays by remember(activeReqId) { mutableStateOf("14") }
    var offerIncoterms by remember(activeReqId) { mutableStateOf(activeReq?.incoterms?.takeIf { it.isNotBlank() } ?: "CIF") }
    var offerValidUntil by remember(activeReqId) { mutableStateOf(LocalDate.now().plusDays(14).toString()) }
    var localError by remember(activeReqId) { mutableStateOf<String?>(null) }

    val priceInvalidError = stringResource(R.string.offer_price_invalid_error)
    val moqInvalidError = stringResource(R.string.offer_moq_invalid_error)
    val leadInvalidError = stringResource(R.string.offer_lead_invalid_error)
    val dateInvalidError = stringResource(R.string.rfq_date_invalid_error)

    val offers = if (sortMode == "lead") {
        state.offers.sortedBy { it.leadDays }
    } else {
        state.offers.sortedBy { it.price.toDoubleOrNull() ?: Double.MAX_VALUE }
    }

    val myCompanyId = session?.companyId
    val visibleOffers = if (isSupplier && myCompanyId != null) {
        offers.filter { it.supplierCompany == myCompanyId }
    } else {
        offers
    }

    val safeSelectedIndex = selectedIndex.coerceIn(0, (visibleOffers.size - 1).coerceAtLeast(0))
    val chosenOffer = visibleOffers.getOrNull(safeSelectedIndex)
    val showStickyConfirm = chosenOffer != null && roleCode == "buyer" && !isRfqConfirmed

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSupplier) {
                            pickByLang(currentLang, "我的报价与投标", "Мои предложения", "My Quotes")
                        } else {
                            stringResource(R.string.compare_title)
                        },
                        color = TextMain,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isSupplier) {
                            pickByLang(currentLang, "暗标模式 · 仅查看与提交本公司报价", "Закрытые торги · только ваши КП", "Sealed-bid · your company quotes only")
                        } else {
                            stringResource(R.string.compare_live_sub)
                        },
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PillBadge(
                    if (isSupplier) pickByLang(currentLang, "报价提交", "Подача КП", "Quote")
                    else pickByLang(currentLang, "比价选标", "Сравнение", "Compare"),
                    BrandBlueSoft,
                    BrandBlue
                )
            }

            // Compact Collapsible RFQ Switcher (replaces bulky always-open filter + horizontal scroll strip)
            if (state.requests.isNotEmpty()) {
                val activeChipSummary = activeReq?.let { req ->
                    val t = pickTranslatedTitle(currentLang, req.title, req.titleTranslated, "")
                    listOf(req.number, t).filter { it.isNotBlank() }.joinToString(" · ")
                } ?: pickByLang(currentLang, "选择询价单", "Выбрать запрос", "Select RFQ")

                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRfqPicker = !showRfqPicker },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = pickByLang(currentLang, "当前询价单", "Текущий запрос", "Active RFQ"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = activeChipSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrandBlueSoft,
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = pickByLang(
                                            currentLang,
                                            "切换 (${state.requests.size})",
                                            "Сменить (${state.requests.size})",
                                            "Switch (${state.requests.size})"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandBlue
                                    )
                                    Icon(
                                        imageVector = if (showRfqPicker) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (showRfqPicker) {
                            HorizontalDivider(color = CardBorder)
                            OutlinedTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                label = { Text(stringResource(R.string.rfq_filter_placeholder)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("all", "open", "quoted", "confirmed").forEach { st ->
                                    FilterChip(
                                        selected = statusFilter == st,
                                        onClick = { statusFilter = st },
                                        label = {
                                            Text(
                                                if (st == "all") stringResource(R.string.filter_all) else localizedStatus(st),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                            if (filteredRequests.isEmpty()) {
                                Text(
                                    text = pickByLang(currentLang, "没有匹配的询价单", "Нет подходящих запросов", "No matching RFQs"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    filteredRequests.forEach { req ->
                                        val isCurrent = state.activeRequestId == req.id
                                        val rfqTitle = pickTranslatedTitle(currentLang, req.title, req.titleTranslated, "")
                                        val cp = pickByLang(currentLang, req.companyNameCn, req.companyNameRu, "")
                                        Surface(
                                            onClick = {
                                                selectedIndex = 0
                                                viewModel.selectRequest(req.id)
                                                showRfqPicker = false
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) BrandBlueSoft.copy(alpha = 0.55f) else PageBg,
                                            border = if (isCurrent) BorderStroke(1.dp, BrandBlue) else null,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                    Text(
                                                        text = listOf(req.number, rfqTitle).filter { it.isNotBlank() }.joinToString(" · "),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isCurrent) BrandBlue else TextMain,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (cp.isNotBlank()) {
                                                        Text(
                                                            text = cp,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextMuted,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                PillBadge(
                                                    localizedStatus(req.status),
                                                    if (req.status.equals("confirmed", ignoreCase = true)) StatusAmberSoft else CardWhite,
                                                    if (req.status.equals("confirmed", ignoreCase = true)) StatusAmber else TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            state.bannerMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusGreenSoft,
                    modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
                ) {
                    Text(pickBilingualMessage(currentLang, msg), color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }
            (localError ?: state.errorMessage)?.let { err ->
                Surface(shape = RoundedCornerShape(10.dp), color = StatusRedSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            // Active RFQ Structured 2x2 Summary Card
            val unitLabel = localizedUnit(currentLang, activeReq?.unit ?: "pcs")
            activeReq?.let { req ->
                val reqTitle = pickTranslatedTitle(currentLang, req.title, req.titleTranslated, req.number)
                val qtyDisplay = if (!req.qtyMin.isNullOrBlank() && !req.qtyMax.isNullOrBlank() && req.qtyMin != req.qtyMax) {
                    "${formatQtyDisplay(req.qtyMin)}–${formatQtyDisplay(req.qtyMax)} $unitLabel"
                } else {
                    "${formatQtyDisplay(req.qty)} $unitLabel"
                }
                val buyerCompany = pickByLang(currentLang, req.companyNameCn, req.companyNameRu, "")
                val targetVal = req.targetPrice?.toDoubleOrNull()
                val targetDisplay = when {
                    targetVal != null -> "${formatMoney(targetVal)} ${req.currency}"
                    !req.targetPrice.isNullOrBlank() -> "${req.targetPrice} ${req.currency}"
                    else -> "—"
                }

                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(req.number, color = BrandBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            PillBadge(localizedStatus(req.status), if (isRfqConfirmed) StatusAmberSoft else BrandBlueSoft, if (isRfqConfirmed) StatusAmber else BrandBlue)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = reqTitle,
                                color = TextMain,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (buyerCompany.isNotBlank()) {
                                Text(
                                    text = buyerCompany,
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PageBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = pickByLang(currentLang, "采购数量", "Объём", "Quantity"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = qtyDisplay,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = pickByLang(currentLang, "目标价", "Целевая цена", "Target Price"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = targetDisplay,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val incotermsText = req.incoterms?.takeIf { it.isNotBlank() }?.let { localizedIncotermsChip(currentLang, it) }
                                val deadlineText = req.deadline?.takeIf { it.isNotBlank() }
                                if (incotermsText != null || deadlineText != null) {
                                    HorizontalDivider(color = CardBorder)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = pickByLang(currentLang, "贸易条款", "Условия (Incoterms)", "Incoterms"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                            Text(
                                                text = incotermsText ?: "—",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = TextMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = pickByLang(currentLang, "截止日期", "Срок до", "Deadline"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                            Text(
                                                text = deadlineText ?: "—",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = TextMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isRfqConfirmed) {
                Surface(shape = RoundedCornerShape(10.dp), color = StatusAmberSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.rfq_confirmed_locked_hint), color = StatusAmber, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            // FR-012 (UC-02): Supplier Offer Submission Form
            if (isSupplier && activeReqId != null && !isRfqConfirmed) {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.offer_submit_title),
                            color = BrandBlue,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = offerPrice,
                                onValueChange = { offerPrice = it; localError = null },
                                label = { Text(stringResource(R.string.offer_price_label, offerCurrency)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = offerMoq,
                                onValueChange = { offerMoq = it; localError = null },
                                label = { Text(stringResource(R.string.offer_moq_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(stringResource(R.string.rfq_currency_label), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("CNY", "RUB", "USD").forEach { cur ->
                                FilterChip(
                                    selected = offerCurrency == cur,
                                    onClick = { offerCurrency = cur },
                                    label = { Text(cur, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                        Text(stringResource(R.string.rfq_incoterms_label), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("CIF", "FOB", "EXW", "DAP", "DDP").forEach { term ->
                                FilterChip(
                                    selected = offerIncoterms == term,
                                    onClick = { offerIncoterms = term },
                                    label = { Text(localizedIncotermsChip(currentLang, term), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                )
                            }
                        }
                        val offerIncotermsHint = localizedIncotermsHint(currentLang, offerIncoterms)
                        if (offerIncotermsHint.isNotBlank()) {
                            Text(offerIncotermsHint, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = offerLeadDays,
                                onValueChange = { offerLeadDays = it.filter { ch -> ch.isDigit() }; localError = null },
                                label = { Text(stringResource(R.string.offer_lead_days_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = offerValidUntil,
                                onValueChange = { offerValidUntil = it; localError = null },
                                label = { Text(stringResource(R.string.offer_valid_until_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            enabled = !state.isLoading,
                            onClick = {
                                val p = offerPrice.trim().toDoubleOrNull()
                                if (p == null || p <= 0.0) {
                                    localError = priceInvalidError
                                    return@Button
                                }
                                val m = offerMoq.trim().toDoubleOrNull()
                                if (m == null || m <= 0.0) {
                                    localError = moqInvalidError
                                    return@Button
                                }
                                val ld = offerLeadDays.trim().toIntOrNull()
                                if (ld == null || ld < 1) {
                                    localError = leadInvalidError
                                    return@Button
                                }
                                val vu = offerValidUntil.trim()
                                if (runCatching { LocalDate.parse(vu) }.isFailure) {
                                    localError = dateInvalidError
                                    return@Button
                                }
                                localError = null
                                viewModel.submitOffer(
                                    requestId = activeReqId,
                                    price = offerPrice.trim(),
                                    currency = offerCurrency,
                                    moq = offerMoq.trim(),
                                    leadDays = ld,
                                    incoterms = offerIncoterms.ifBlank { "CIF" },
                                    validUntil = vu
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (state.isLoading) stringResource(R.string.connecting_label) else stringResource(R.string.offer_submit_btn))
                        }
                    }
                }
            }

            if (isSupplier) {
                Text(
                    text = pickByLang(
                        currentLang,
                        "暗标保护：仅展示本企业提交的报价，竞品报价已隐藏。",
                        "Закрытый тендер: отображаются только оферты вашей компании.",
                        "Sealed-bid protection: only your company's quotes are shown."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Offers Count + Compact Sort Dropdown Row
            if (visibleOffers.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pickByLang(
                            currentLang,
                            "共 ${visibleOffers.size} 份报价",
                            "Предложений: ${visibleOffers.size}",
                            "${visibleOffers.size} quotes"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextMain
                    )
                    if (!isSupplier && visibleOffers.size > 1) {
                        Box {
                            Surface(
                                onClick = { showSortMenu = true },
                                shape = RoundedCornerShape(20.dp),
                                color = BrandBlueSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (sortMode == "lead") {
                                            pickByLang(currentLang, "排序：按交期", "Сорт.: Срок", "Sort: Lead time")
                                        } else {
                                            pickByLang(currentLang, "排序：按价格", "Сорт.: Цена", "Sort: Price")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandBlue
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.rfq_sort_price),
                                            fontWeight = if (sortMode == "price") FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortMode == "price") BrandBlue else TextMain
                                        )
                                    },
                                    onClick = {
                                        sortMode = "price"
                                        selectedIndex = 0
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.rfq_sort_lead),
                                            fontWeight = if (sortMode == "lead") FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortMode == "lead") BrandBlue else TextMain
                                        )
                                    },
                                    onClick = {
                                        sortMode = "lead"
                                        selectedIndex = 0
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (visibleOffers.isEmpty()) {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isSupplier) {
                            pickByLang(
                                currentLang,
                                "您尚未对该询盘提交报价，可在上方填写并提交。",
                                "Вы ещё не подавали оферту по этому запросу — заполните форму выше.",
                                "You haven't submitted a quote for this RFQ yet."
                            )
                        } else {
                            stringResource(R.string.compare_empty_hint)
                        },
                        modifier = Modifier.padding(14.dp),
                        color = TextMuted
                    )
                }
            } else {
                val minLeadDays = visibleOffers.minOfOrNull { it.leadDays }
                val targetPriceVal = activeReq?.targetPrice?.toDoubleOrNull()

                visibleOffers.forEachIndexed { idx, offer ->
                    val isSelected = !isSupplier && safeSelectedIndex == idx
                    val offerVal = offer.price.toDoubleOrNull()
                    val formattedPrice = if (offerVal != null) "${formatMoney(offerVal)} ${offer.currency}" else "${offer.price} ${offer.currency}"
                    val approxText = offerVal?.let { formatApproxConversion(currentLang, it, offer.currency, state.fxRates) }

                    // Diff vs target price when currencies match
                    val diffPct = if (offerVal != null && targetPriceVal != null && targetPriceVal > 0.0 && offer.currency.equals(activeReq?.currency, ignoreCase = true)) {
                        ((offerVal - targetPriceVal) / targetPriceVal) * 100.0
                    } else null

                    val isFastest = visibleOffers.size > 1 && minLeadDays != null && offer.leadDays == minLeadDays
                    val primarySupplierName = pickByLang(currentLang, offer.supplierCompanyCn, offer.supplierCompanyRu, "#${offer.supplierCompany}")
                    val secondarySupplierName = when {
                        currentLang.startsWith("zh") -> offer.supplierCompanyRu?.takeIf { it.isNotBlank() && it != primarySupplierName }
                        else -> offer.supplierCompanyCn?.takeIf { it.isNotBlank() && it != primarySupplierName }
                    }

                    Card(
                        onClick = { if (!isSupplier) selectedIndex = idx },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isSelected) BrandBlueSoft.copy(alpha = 0.25f) else CardWhite),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandBlue else CardBorder)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 1. Supplier Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isSupplier) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedIndex = idx },
                                        colors = RadioButtonDefaults.colors(selectedColor = BrandBlue),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = primarySupplierName,
                                        color = TextMain,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (secondarySupplierName != null) {
                                        Text(
                                            text = secondarySupplierName,
                                            color = TextMuted,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!isSupplier && idx == 0) {
                                    val topBadge = if (sortMode == "lead") {
                                        pickByLang(currentLang, "最快交期", "Быстрее всех", "Fastest")
                                    } else {
                                        stringResource(R.string.compare_best_badge)
                                    }
                                    PillBadge(topBadge, BrandBlue, CardWhite)
                                }
                            }

                            // 2. Price + Target Diff Badge + Cross-border Reference Conversion
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formattedPrice,
                                        color = if (isSelected) BrandBlue else TextMain,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (diffPct != null) {
                                        val pctStr = String.format(Locale.US, "%.1f%%", abs(diffPct))
                                        val isGood = diffPct <= 0.0
                                        val diffLabel = if (isGood) {
                                            pickByLang(currentLang, "-$pctStr 低于目标", "-$pctStr ниже цели", "-$pctStr vs target")
                                        } else {
                                            pickByLang(currentLang, "+$pctStr 超目标", "+$pctStr выше цели", "+$pctStr vs target")
                                        }
                                        PillBadge(
                                            text = diffLabel,
                                            bg = if (isGood) StatusGreenSoft else StatusAmberSoft,
                                            fg = if (isGood) StatusGreen else StatusAmber
                                        )
                                    }
                                }
                                if (approxText != null) {
                                    Text(
                                        text = approxText,
                                        color = TextMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            // 3. Separated Scannable Metric Pills (Lead Days / MOQ / Incoterms)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PillBadge(
                                    text = pickByLang(
                                        currentLang,
                                        "交期 ${offer.leadDays} 天",
                                        "Срок ${offer.leadDays} дн.",
                                        "${offer.leadDays}d lead"
                                    ),
                                    bg = if (isFastest) StatusGreenSoft else PageBg,
                                    fg = if (isFastest) StatusGreen else TextMain
                                )
                                PillBadge(
                                    text = "MOQ ${formatQtyDisplay(offer.moq)} $unitLabel",
                                    bg = PageBg,
                                    fg = TextMain
                                )
                                PillBadge(
                                    text = localizedIncotermsChip(currentLang, offer.incoterms),
                                    bg = BrandBlueSoft,
                                    fg = BrandBlue
                                )
                            }

                            // 4. Footer Terms & Status
                            HorizontalDivider(color = CardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "有效期至 ${offer.validUntil}",
                                        "Действует до ${offer.validUntil}",
                                        "Valid until ${offer.validUntil}"
                                    ),
                                    color = TextMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = if (isSelected && !isRfqConfirmed) {
                                        pickByLang(currentLang, "已选中 · 可生成订单", "Выбрано · готово к заказу", "Selected · ready to order")
                                    } else {
                                        localizedStatus(offer.status)
                                    },
                                    color = if (isSelected && !isRfqConfirmed) StatusGreen else TextMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected && !isRfqConfirmed) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Sticky Bottom Confirmation Bar (Buyer only, active RFQ)
        if (showStickyConfirm && chosenOffer != null) {
            val chosenName = pickByLang(currentLang, chosenOffer.supplierCompanyCn, chosenOffer.supplierCompanyRu, "#${chosenOffer.supplierCompany}")
            val chosenPriceVal = chosenOffer.price.toDoubleOrNull()
            val chosenPriceFmt = if (chosenPriceVal != null) "${formatMoney(chosenPriceVal)} ${chosenOffer.currency}" else "${chosenOffer.price} ${chosenOffer.currency}"
            Surface(
                color = CardWhite,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = CardBorder)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pickByLang(currentLang, "已选：$chosenName", "Выбрано: $chosenName", "Selected: $chosenName"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = chosenPriceFmt,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue
                            )
                        }
                        PrimaryBottomButton(
                            text = stringResource(R.string.compare_confirm_btn, chosenOffer.price, chosenOffer.currency),
                            onClick = {
                                viewModel.selectOfferForSigning(chosenOffer)
                                onConfirmOffer()
                            }
                        )
                    }
                }
            }
        }
    }
}

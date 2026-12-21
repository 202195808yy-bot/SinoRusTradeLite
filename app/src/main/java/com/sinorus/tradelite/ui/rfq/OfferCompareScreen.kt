package com.sinorus.tradelite.ui.rfq

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedIncotermsChip
import com.sinorus.tradelite.core.localizedIncotermsHint
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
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
import java.time.LocalDate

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

    // FR-012: Filter RFQs by status, counterparty/number, or date
    var filterQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    // FR-014: Sort offers by price or lead time
    var sortMode by remember { mutableStateOf("price") }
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
                Text(
                    text = if (roleCode == "supplier") {
                        pickByLang(currentLang, "我的报价与投标", "Мои предложения", "My Quotes")
                    } else {
                        stringResource(R.string.compare_title)
                    },
                    color = TextMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (roleCode == "supplier") {
                        pickByLang(currentLang, "暗标模式 · 仅查看与提交本公司报价", "Закрытые торги · только ваши КП", "Sealed-bid · your company quotes only")
                    } else {
                        stringResource(R.string.compare_live_sub)
                    },
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            PillBadge(
                if (roleCode == "supplier") pickByLang(currentLang, "报价提交", "Подача КП", "Quote")
                else pickByLang(currentLang, "比价选标", "Сравнение", "Compare"),
                BrandBlueSoft,
                BrandBlue
            )
        }

        // FR-012: RFQ Filter Bar (status + counterparty/date search + RFQ chips)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            label = { Text(if (st == "all") stringResource(R.string.filter_all) else localizedStatus(st), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                if (filteredRequests.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredRequests.forEach { req ->
                            val rfqTitle = pickTranslatedTitle(currentLang, req.title, req.titleTranslated, "")
                            val cp = pickByLang(currentLang, req.companyNameCn, req.companyNameRu, "")
                            val chipLabel = listOf(req.number, rfqTitle, cp).filter { it.isNotBlank() }.joinToString(" · ")
                            FilterChip(
                                selected = state.activeRequestId == req.id,
                                onClick = {
                                    selectedIndex = 0
                                    viewModel.selectRequest(req.id)
                                },
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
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

        activeReq?.let { req ->
            val reqTitle = pickTranslatedTitle(currentLang, req.title, req.titleTranslated, req.number)
            val unitLabel = localizedUnit(currentLang, req.unit)
            val qtyDisplay = if (!req.qtyMin.isNullOrBlank() && !req.qtyMax.isNullOrBlank() && req.qtyMin != req.qtyMax) {
                "${formatQtyDisplay(req.qtyMin)}–${formatQtyDisplay(req.qtyMax)} $unitLabel"
            } else {
                "${formatQtyDisplay(req.qty)} $unitLabel"
            }
            val buyerCompany = pickByLang(currentLang, req.companyNameCn, req.companyNameRu, "")
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(req.number, color = BrandBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        PillBadge(localizedStatus(req.status), if (isRfqConfirmed) StatusAmberSoft else BrandBlueSoft, if (isRfqConfirmed) StatusAmber else BrandBlue)
                    }
                    Text("$reqTitle · $qtyDisplay", color = TextMain, fontWeight = FontWeight.Bold)
                    if (buyerCompany.isNotBlank()) {
                        Text(buyerCompany, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    val metaParts = buildList {
                        req.targetPrice?.takeIf { it.isNotBlank() }?.let { add(stringResource(R.string.offer_rfq_summary_target, it, req.currency)) }
                        req.incoterms?.takeIf { it.isNotBlank() }?.let { add(localizedIncotermsChip(currentLang, it)) }
                        req.deadline?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(metaParts.joinToString(" · "), color = TextMuted, style = MaterialTheme.typography.labelSmall)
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
        if (roleCode == "supplier" && activeReqId != null && !isRfqConfirmed) {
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

        val isSupplier = roleCode == "supplier"
        val myCompanyId = session?.companyId
        val visibleOffers = if (isSupplier && myCompanyId != null) {
            offers.filter { it.supplierCompany == myCompanyId }
        } else {
            offers
        }

        // FR-014: Sort Offers Toggle (Price vs Lead Time) — buyers/admins comparing multiple quotes
        if (!isSupplier && visibleOffers.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sortMode == "price",
                    onClick = { sortMode = "price"; selectedIndex = 0 },
                    label = { Text(stringResource(R.string.rfq_sort_price), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
                FilterChip(
                    selected = sortMode == "lead",
                    onClick = { sortMode = "lead"; selectedIndex = 0 },
                    label = { Text(stringResource(R.string.rfq_sort_lead), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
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
            visibleOffers.forEachIndexed { idx, offer ->
                val isSelected = !isSupplier && selectedIndex == idx
                Card(
                    onClick = { if (!isSupplier) selectedIndex = idx },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) BrandBlueSoft.copy(alpha = 0.35f) else CardWhite),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandBlue else CardBorder)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isSupplier) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedIndex = idx },
                                    colors = RadioButtonDefaults.colors(selectedColor = BrandBlue)
                                )
                            }
                            Text(
                                text = pickByLang(currentLang, offer.supplierCompanyCn, offer.supplierCompanyRu, "#${offer.supplierCompany}"),
                                color = TextMain,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isSupplier && idx == 0) PillBadge(stringResource(R.string.compare_best_badge), BrandBlue, CardWhite)
                        }
                        Text("${offer.price} ${offer.currency}", color = BrandBlue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        PillBadge(
                            stringResource(R.string.compare_offer_meta, offer.incoterms, offer.leadDays, formatQtyDisplay(offer.moq), localizedStatus(offer.status)),
                            StatusAmberSoft,
                            StatusAmber
                        )
                    }
                }
            }

            val chosen = visibleOffers.getOrNull(selectedIndex)
            if (chosen != null && roleCode == "buyer" && !isRfqConfirmed) {
                PrimaryBottomButton(
                    text = stringResource(R.string.compare_confirm_btn, chosen.price, chosen.currency),
                    onClick = {
                        viewModel.selectOfferForSigning(chosen)
                        onConfirmOffer()
                    }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

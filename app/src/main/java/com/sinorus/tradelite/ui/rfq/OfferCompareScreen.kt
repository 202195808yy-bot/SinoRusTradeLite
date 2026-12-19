package com.sinorus.tradelite.ui.rfq

import androidx.compose.foundation.BorderStroke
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
import com.sinorus.tradelite.core.localizedStatus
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
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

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

    // FR-012 (UC-02): Supplier offer submission fields
    var offerPrice by remember { mutableStateOf("81500.00") }
    var offerMoq by remember { mutableStateOf("500.000") }
    var offerLeadDays by remember { mutableStateOf("14") }
    var offerIncoterms by remember { mutableStateOf("CIF") }
    var offerValidUntil by remember { mutableStateOf("2026-12-31") }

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
                Text(stringResource(R.string.compare_title), color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.compare_live_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
            PillBadge(if (roleCode == "supplier") "UC-02" else "UC-04", BrandBlueSoft, BrandBlue)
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
                            label = { Text(if (st == "all") stringResource(R.string.filter_all) else localizedStatus(st), style = MaterialTheme.typography.labelSmall) }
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
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        state.bannerMessage?.let { msg ->
            Surface(shape = RoundedCornerShape(10.dp), color = StatusGreenSoft, modifier = Modifier.fillMaxWidth()) {
                Text(pickBilingualMessage(currentLang, msg), color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        state.errorMessage?.let { err ->
            Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall)
        }

        val activeReq = filteredRequests.firstOrNull { it.id == state.activeRequestId }
            ?: state.requests.firstOrNull { it.id == state.activeRequestId }
            ?: filteredRequests.firstOrNull()
        val activeReqId = activeReq?.id
        val isRfqConfirmed = activeReq?.status.equals("confirmed", ignoreCase = true)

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
                            onValueChange = { offerPrice = it },
                            label = { Text(stringResource(R.string.offer_price_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = offerMoq,
                            onValueChange = { offerMoq = it },
                            label = { Text(stringResource(R.string.offer_moq_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = offerLeadDays,
                            onValueChange = { offerLeadDays = it.filter { ch -> ch.isDigit() } },
                            label = { Text(stringResource(R.string.offer_lead_days_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = offerIncoterms,
                            onValueChange = { offerIncoterms = it.take(8) },
                            label = { Text(stringResource(R.string.rfq_incoterms_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = offerValidUntil,
                        onValueChange = { offerValidUntil = it },
                        label = { Text(stringResource(R.string.offer_valid_until_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.submitOffer(
                                requestId = activeReqId,
                                price = offerPrice.ifBlank { "80000.00" },
                                moq = offerMoq.ifBlank { "100.000" },
                                leadDays = offerLeadDays.toIntOrNull() ?: 14,
                                incoterms = offerIncoterms.ifBlank { "CIF" },
                                validUntil = offerValidUntil.ifBlank { "2026-12-31" }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.offer_submit_btn))
                    }
                }
            }
        }

        // FR-014: Sort Offers Toggle (Price vs Lead Time)
        if (offers.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sortMode == "price",
                    onClick = { sortMode = "price"; selectedIndex = 0 },
                    label = { Text(stringResource(R.string.rfq_sort_price), style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = sortMode == "lead",
                    onClick = { sortMode = "lead"; selectedIndex = 0 },
                    label = { Text(stringResource(R.string.rfq_sort_lead), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (offers.isEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.compare_empty_hint), modifier = Modifier.padding(14.dp), color = TextMuted)
            }
        } else {
            offers.forEachIndexed { idx, offer ->
                val isSelected = selectedIndex == idx
                Card(
                    onClick = { selectedIndex = idx },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) BrandBlueSoft.copy(alpha = 0.35f) else CardWhite),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandBlue else CardBorder)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedIndex = idx },
                                colors = RadioButtonDefaults.colors(selectedColor = BrandBlue)
                            )
                            Text(
                                text = pickByLang(currentLang, offer.supplierCompanyCn, offer.supplierCompanyRu, "#${offer.supplierCompany}"),
                                color = TextMain,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (idx == 0) PillBadge(stringResource(R.string.compare_best_badge), BrandBlue, CardWhite)
                        }
                        Text("${offer.price} ${offer.currency}", color = BrandBlue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        PillBadge(
                            stringResource(R.string.compare_offer_meta, offer.incoterms, offer.leadDays, offer.moq, localizedStatus(offer.status)),
                            StatusAmberSoft,
                            StatusAmber
                        )
                    }
                }
            }

            val chosen = offers.getOrNull(selectedIndex)
            if (chosen != null && roleCode == "buyer" && !isRfqConfirmed) {
                PrimaryBottomButton(
                    text = stringResource(R.string.compare_confirm_btn),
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

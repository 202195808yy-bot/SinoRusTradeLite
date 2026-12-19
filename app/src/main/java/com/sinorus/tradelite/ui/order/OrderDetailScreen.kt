package com.sinorus.tradelite.ui.order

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.formatQtyDisplay
import com.sinorus.tradelite.core.localizedIncidentType
import com.sinorus.tradelite.core.localizedStage
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickBilingualMessage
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
import com.sinorus.tradelite.navigation.Routes
import com.sinorus.tradelite.ui.TradeAppViewModel
import java.time.LocalDate

private val STAGE_ALLOWED_ROLES = mapOf(
    "RFQ_CONFIRMED" to setOf("buyer", "supplier", "admin"),
    "PRODUCTION" to setOf("supplier", "admin"),
    "PACKAGING" to setOf("supplier", "admin"),
    "DISPATCHED" to setOf("supplier", "logistics", "admin"),
    "CUSTOMS" to setOf("customs", "admin"),
    "DELIVERED" to setOf("logistics", "buyer", "admin"),
    "SETTLED" to setOf("finance", "buyer", "admin")
)

@Composable
fun OrderDetailScreen(
    viewModel: TradeAppViewModel,
    onNavigate: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val roleCode = session?.roleCode ?: "buyer"
    val canCommercial = roleCode in setOf("buyer", "supplier", "finance", "admin")

    // FR-016: Filter orders by status, counterparty/order number, and date
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    val filteredOrders = state.orders.filter { ord ->
        val matchesStatus = statusFilter == "all" || ord.status.equals(statusFilter, ignoreCase = true)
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

    val activeOrder = filteredOrders.firstOrNull { it.id == state.selectedOrderId }
        ?: filteredOrders.firstOrNull()
        ?: state.orders.firstOrNull()

    // FR-017: 5-Tab Detail Workspace (Stages, Shipments, Docs, Incidents, Chat)
    var activeTab by remember { mutableIntStateOf(0) }

    // FR-018: Stage completion dialog state (date + note + photo proof URL)
    var pendingStageCode by remember { mutableStateOf<String?>(null) }
    var stageDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var stageNote by remember { mutableStateOf("") }
    var stagePhoto by remember { mutableStateOf("") }

    // FR-019: Batch dispatch form fields
    var shipQty by remember { mutableStateOf("") }
    var shipDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var shipVehicle by remember { mutableStateOf("TRK-8821-CN") }
    var shipDocRef by remember { mutableStateOf("CMR-2026-0917") }

    // FR-020: Incident reporting form fields
    var incType by remember { mutableStateOf("delay") }
    var incDesc by remember { mutableStateOf("") }
    var incPhoto by remember { mutableStateOf("") }
    var incItem by remember { mutableStateOf("") }

    // Stage completion modal (FR-018)
    if (pendingStageCode != null && activeOrder != null) {
        val codeToComplete = pendingStageCode!!
        AlertDialog(
            onDismissRequest = { pendingStageCode = null },
            title = { Text(stringResource(R.string.stage_dialog_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(localizedStage(codeToComplete), color = BrandBlue, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = stageDate,
                        onValueChange = { stageDate = it },
                        label = { Text(stringResource(R.string.stage_date_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = stageNote,
                        onValueChange = { stageNote = it },
                        label = { Text(stringResource(R.string.stage_note_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = stagePhoto,
                        onValueChange = { stagePhoto = it },
                        label = { Text(stringResource(R.string.stage_photo_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.completeStage(
                        orderId = activeOrder.id,
                        orderNumber = activeOrder.number,
                        stageCode = codeToComplete,
                        actualDate = stageDate.ifBlank { null },
                        note = stageNote,
                        photoUrl = stagePhoto
                    )
                    pendingStageCode = null
                    stageNote = ""
                    stagePhoto = ""
                }) {
                    Text(stringResource(R.string.stage_complete_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStageCode = null }) {
                    Text("✕")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = activeOrder?.let { "${it.number} · ${localizedStatus(it.status)}" } ?: stringResource(R.string.order_detail_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextMain
        )

        // FR-016: Search & Filter Orders Bar (Order #, Counterparty, Status, Date)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.order_filter_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all", "in_progress", "delivered", "completed").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(localizedStatus(st), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (filteredOrders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredOrders.forEach { ord ->
                            FilterChip(
                                selected = activeOrder?.id == ord.id,
                                onClick = { viewModel.selectOrder(ord.id) },
                                label = { Text(ord.number, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        state.bannerMessage?.let { rawMsg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
            ) {
                Text(pickBilingualMessage(currentLang, rawMsg), color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        state.errorMessage?.let { err ->
            Surface(shape = RoundedCornerShape(10.dp), color = StatusRedSoft, modifier = Modifier.fillMaxWidth()) {
                Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        activeOrder?.let { ord ->
            val totalStages = ord.stages.size.coerceAtLeast(1)
            val doneStages = ord.stages.count { it.status == "completed" }
            val progress = doneStages.toFloat() / totalStages.toFloat()
            val itemQtyText = if (!ord.requestQty.isNullOrBlank()) " · ${formatQtyDisplay(ord.requestQty)} ${localizedUnit(currentLang, ord.requestUnit)}" else ""
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val displayTitle = pickTranslatedTitle(currentLang, ord.requestTitle, ord.requestTitleTranslated, ord.number)
                    Text("$displayTitle$itemQtyText", fontWeight = FontWeight.Bold, color = TextMain)
                    Text(
                        text = stringResource(R.string.order_supplier_label, pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu)),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    if (canCommercial) {
                        Text("${ord.totalAmount} ${ord.currency}", color = BrandBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = stringResource(R.string.order_progress_label, doneStages, ord.stages.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = BrandBlue,
                        trackColor = BrandBlueSoft
                    )
                    state.lastSignatureSha256?.let { sig ->
                        Text(
                            text = "SHA-256: ${sig.take(24)}...",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Quick action chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (roleCode in setOf("supplier", "logistics", "customs")) {
                AssistChip(onClick = { onNavigate(Routes.SCANNER) }, label = { Text(stringResource(R.string.order_chip_scan), maxLines = 1) })
            }
            AssistChip(onClick = { onNavigate(Routes.TRACKING) }, label = { Text(stringResource(R.string.order_chip_track), maxLines = 1) })
            AssistChip(
                onClick = {
                    activeOrder?.let { viewModel.selectDocOrder(it.id) }
                    onNavigate(Routes.DOCUMENTS)
                },
                label = { Text(stringResource(R.string.order_chip_docs), maxLines = 1) }
            )
            if (canCommercial) {
                AssistChip(onClick = { onNavigate(Routes.PAYMENTS) }, label = { Text(stringResource(R.string.order_chip_pay), maxLines = 1) })
            }
        }

        // FR-017: 5-Tab Workspace inside Order Detail
        val tabTitles = listOf(
            stringResource(R.string.order_tab_stages),
            stringResource(R.string.order_tab_shipments),
            stringResource(R.string.order_tab_docs),
            stringResource(R.string.order_tab_incidents),
            stringResource(R.string.order_tab_chat)
        )
        TabRow(selectedTabIndex = activeTab) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        if (activeOrder == null) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.order_empty_hint), modifier = Modifier.padding(14.dp), color = TextMuted)
            }
        } else {
            when (activeTab) {
                0 -> {
                    // Tab 0: Stages (FR-018 with Role Guard + Date/Note/Photo Dialog)
                    activeOrder.stages.forEach { st ->
                        val isDone = st.status == "completed"
                        val canComplete = !isDone && roleCode in (STAGE_ALLOWED_ROLES[st.stageCode] ?: setOf("supplier", "logistics", "admin"))
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(localizedStage(st.stageCode), fontWeight = FontWeight.Bold, color = TextMain)
                                    Text(
                                        text = stringResource(R.string.stage_plan_label, st.plannedDate) +
                                            (st.actualDate?.let { " · " + stringResource(R.string.stage_fact_label, it) } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                if (isDone) {
                                    PillBadge(localizedStatus(st.status), StatusGreenSoft, StatusGreen)
                                } else if (canComplete) {
                                    Button(onClick = {
                                        stageDate = LocalDate.now().toString()
                                        pendingStageCode = st.stageCode
                                    }) {
                                        Text(stringResource(R.string.stage_complete_btn), style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    PillBadge(localizedStatus(st.status), StatusAmberSoft, StatusAmber)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Tab 1: Batch Shipments (FR-019 / UC-06)
                    val orderShipments = state.shipments.filter { it.order == activeOrder.id }
                    orderShipments.forEach { shp ->
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(shp.number, fontWeight = FontWeight.Bold, color = BrandBlue)
                                    PillBadge(localizedStatus(shp.status), StatusGreenSoft, StatusGreen)
                                }
                                Text("${shp.carrierNameRu ?: "—"} · ${shp.vehicleNo ?: "—"} · ${shp.trackingNo ?: "—"}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                    }
                    if (roleCode in setOf("supplier", "logistics", "admin")) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.shipment_form_title), color = BrandBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                OutlinedTextField(
                                    value = shipQty,
                                    onValueChange = { shipQty = it },
                                    label = { Text(stringResource(R.string.shipment_qty_label)) },
                                    placeholder = { Text("${formatQtyDisplay(activeOrder.requestQty).ifEmpty { "500" }} ${localizedUnit(currentLang, activeOrder.requestUnit)}") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shipDate,
                                    onValueChange = { shipDate = it },
                                    label = { Text(stringResource(R.string.shipment_date_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shipVehicle,
                                    onValueChange = { shipVehicle = it },
                                    label = { Text(stringResource(R.string.shipment_vehicle_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shipDocRef,
                                    onValueChange = { shipDocRef = it },
                                    label = { Text(stringResource(R.string.shipment_doc_ref_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        viewModel.createShipment(
                                            orderId = activeOrder.id,
                                            vehicleNo = shipVehicle,
                                            trackingNo = null,
                                            departureDate = shipDate,
                                            shippedQty = shipQty.ifBlank { "${formatQtyDisplay(activeOrder.requestQty).ifEmpty { "1" }} ${localizedUnit(currentLang, activeOrder.requestUnit)}" },
                                            docRef = shipDocRef
                                        )
                                        shipQty = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.shipment_submit_btn))
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Tab 2: Linked Customs Documents
                    val orderDocs = state.documents.filter { it.order == activeOrder.id }
                    orderDocs.forEach { doc ->
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(pickByLang(currentLang, doc.typeNameCn, doc.typeNameRu, doc.typeCode ?: "DOC"), fontWeight = FontWeight.Bold, color = TextMain)
                                    Text("SHA-256: ${doc.fileHash.take(16)}...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                PillBadge(localizedStatus(doc.status), if (doc.status == "verified") StatusGreenSoft else StatusAmberSoft, if (doc.status == "verified") StatusGreen else StatusAmber)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.selectDocOrder(activeOrder.id)
                            onNavigate(Routes.DOCUMENTS)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.order_chip_docs))
                    }
                }
                3 -> {
                    // Tab 3: Order Incidents & Reporting Form (FR-020)
                    val orderIncidents = state.incidents.filter { it.order == activeOrder.id }
                    orderIncidents.forEach { inc ->
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(localizedIncidentType(inc.incidentType), fontWeight = FontWeight.Bold, color = StatusRed)
                                    PillBadge(localizedStatus(inc.status), if (inc.status == "open") StatusRedSoft else StatusGreenSoft, if (inc.status == "open") StatusRed else StatusGreen)
                                }
                                Text(inc.description, style = MaterialTheme.typography.bodySmall, color = TextMain)
                                Text("${inc.reporterName ?: "—"} · ${(inc.createdAt ?: "").replace("T", " ").take(16)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                    if (roleCode in setOf("buyer", "supplier", "logistics", "customs", "admin")) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.incident_form_title), color = StatusRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("delay", "damage", "customs_hold", "documents", "packaging_check").forEach { tp ->
                                        FilterChip(
                                            selected = incType == tp,
                                            onClick = { incType = tp },
                                            label = { Text(localizedIncidentType(tp), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = incItem,
                                    onValueChange = { incItem = it },
                                    label = { Text(stringResource(R.string.incident_item_label)) },
                                    placeholder = { Text(pickTranslatedTitle(currentLang, activeOrder.requestTitle, activeOrder.requestTitleTranslated, activeOrder.number)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = incDesc,
                                    onValueChange = { incDesc = it },
                                    label = { Text(stringResource(R.string.incident_desc_label)) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = incPhoto,
                                    onValueChange = { incPhoto = it },
                                    label = { Text(stringResource(R.string.stage_photo_label)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (incDesc.isNotBlank()) {
                                            viewModel.reportIncident(
                                                orderId = activeOrder.id,
                                                incidentType = incType,
                                                description = incDesc,
                                                photoUrl = incPhoto,
                                                affectedItem = incItem.ifBlank { pickTranslatedTitle(currentLang, activeOrder.requestTitle, activeOrder.requestTitleTranslated, activeOrder.number) }
                                            )
                                            incDesc = ""
                                            incPhoto = ""
                                            incItem = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.incident_submit_btn))
                                }
                            }
                        }
                    }
                }
                else -> {
                    // Tab 4: Linked Bilingual Messages
                    val orderThreads = state.threads.filter { it.order == activeOrder.id }
                    val msgs = orderThreads.flatMap { it.messages }.takeLast(5)
                    msgs.forEach { m ->
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(m.senderName ?: "—", fontWeight = FontWeight.Bold, color = BrandBlue, style = MaterialTheme.typography.labelMedium)
                                Text(m.bodyOriginal, style = MaterialTheme.typography.bodySmall, color = TextMain)
                                if (!m.bodyTranslated.isNullOrBlank()) {
                                    Text(m.bodyTranslated, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                    Button(onClick = { onNavigate(Routes.CHAT) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.order_tab_chat))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

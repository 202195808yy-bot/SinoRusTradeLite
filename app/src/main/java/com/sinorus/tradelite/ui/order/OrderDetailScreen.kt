package com.sinorus.tradelite.ui.order

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.formatQtyDisplay
import com.sinorus.tradelite.core.localizeIncidentText
import com.sinorus.tradelite.core.localizePersonName
import com.sinorus.tradelite.core.localizedIncidentStatus
import com.sinorus.tradelite.core.localizedIncidentType
import com.sinorus.tradelite.core.localizedStage
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.localizeTrackingLocation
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val STAGE_ALLOWED_ROLES = mapOf(
    "RFQ_CONFIRMED" to setOf("buyer", "supplier", "admin"),
    "PRODUCTION" to setOf("supplier", "admin"),
    "PACKAGING" to setOf("supplier", "admin"),
    "DISPATCHED" to setOf("supplier", "logistics", "admin"),
    "CUSTOMS" to setOf("customs", "admin"),
    "DELIVERED" to setOf("logistics", "buyer", "admin"),
    "SETTLED" to setOf("finance", "buyer", "admin")
)

private fun stageOwnerLabel(stageCode: String, lang: String): String = when (stageCode.uppercase()) {
    "RFQ_CONFIRMED" -> pickByLang(lang, "采购商 / 供应商", "Покупатель / Поставщик", "Buyer / Supplier")
    "PRODUCTION", "PACKAGING" -> pickByLang(lang, "供应商", "Поставщик", "Supplier")
    "DISPATCHED" -> pickByLang(lang, "供应商(出厂交货) / 物流商(跨境提货)", "Поставщик (выдача) / Логист (забор)", "Supplier (Handoff) / Logistics (Pickup)")
    "CUSTOMS" -> pickByLang(lang, "报关代理", "Таможенный брокер", "Customs Broker")
    "DELIVERED" -> pickByLang(lang, "采购商(验货签收) / 物流商(俄仓交付)", "Покупатель (приёмка) / Логист (доставка)", "Buyer (Receive) / Logistics (Deliver)")
    "SETTLED" -> pickByLang(lang, "采购商 / 财务", "Покупатель / Финансы", "Buyer / Finance")
    else -> pickByLang(lang, "相关方", "Ответственный", "Assignee")
}

private fun localizedTransportMode(mode: String, lang: String): String = when (mode.lowercase()) {
    "rail" -> pickByLang(lang, "🚂 中俄铁路", "🚂 Ж/Д", "🚂 Rail")
    "sea" -> pickByLang(lang, "🚢 海运", "🚢 Море", "🚢 Sea")
    "air" -> pickByLang(lang, "✈️ 空运", "✈️ Авиа", "✈️ Air")
    else -> pickByLang(lang, "🚛 公路汽运", "🚛 Авто", "🚛 Truck")
}

private fun localizedFreightPayer(payer: String, lang: String): String = when (payer.lowercase()) {
    "buyer" -> pickByLang(lang, "买方承担", "Оплата покупателем", "Buyer pays")
    else -> pickByLang(lang, "卖方承担", "Оплата поставщиком", "Supplier pays")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderDetailScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val baseUrl by viewModel.baseUrlFlow.collectAsState()
    val scope = rememberCoroutineScope()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val roleCode = session?.roleCode ?: "buyer"
    val canCommercial = roleCode in setOf("buyer", "supplier", "finance", "admin")

    val activeOrder = state.orders.firstOrNull { it.id == state.selectedOrderId }
        ?: state.orders.firstOrNull()

    val activeOrderBaseTitle = activeOrder?.let {
        pickTranslatedTitle(currentLang, it.requestTitle, it.requestTitleTranslated, it.number)
    }.orEmpty()
    LaunchedEffect(activeOrderBaseTitle, currentLang) {
        if (activeOrderBaseTitle.isNotBlank()) {
            viewModel.ensureDynamicTranslations(listOf(activeOrderBaseTitle), currentLang)
        }
    }

    // FR-017: 5-Tab Detail Workspace (Stages, Shipments, Docs, Incidents, Chat)
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var cameFromStageShortcut by rememberSaveable { mutableStateOf(false) }

    // Intercept system back when user jumped from Stage 4 shortcut into Shipments tab
    BackHandler(enabled = activeTab == 1 && cameFromStageShortcut) {
        activeTab = 0
        cameFromStageShortcut = false
    }

    // FR-018: Stage completion dialog state (date + note + photo proof URL)
    var pendingStageCode by remember { mutableStateOf<String?>(null) }
    var showContractDialog by remember { mutableStateOf(false) }
    var stageDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var stageNote by remember { mutableStateOf("") }
    var stagePhoto by remember { mutableStateOf("") }

    // FR-019: Batch dispatch form fields (transport mode + freight cost & Incoterms payer)
    val orderIncoterms = (activeOrder?.incoterms ?: "CIF").uppercase()
    val defaultFreightPayer = if (orderIncoterms in setOf("EXW", "FCA", "FOB")) "buyer" else "supplier"
    var shipQty by remember { mutableStateOf("") }
    var shipDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var shipMode by remember { mutableStateOf("truck") }
    var shipVehicle by remember { mutableStateOf("TRK-8821-CN") }
    var shipTrackingNo by remember { mutableStateOf("") }
    var shipDocRef by remember { mutableStateOf("CMR-2026-0917") }
    var shipFreightCost by remember { mutableStateOf("") }
    var shipFreightCurrency by remember { mutableStateOf(activeOrder?.currency?.takeIf { it in setOf("CNY", "RUB") } ?: "CNY") }
    var shipFreightPayer by remember(activeOrder?.id, defaultFreightPayer) { mutableStateOf(defaultFreightPayer) }
    var shipCreateFreightInvoice by remember { mutableStateOf(false) }

    // FR-020: Incident reporting & resolution state
    val context = LocalContext.current
    var showIncidentForm by remember { mutableStateOf(false) }
    var incidentFilter by remember { mutableStateOf("all") }
    var showAllIncidents by remember { mutableStateOf(false) }
    var incType by remember { mutableStateOf("delay") }
    var incDesc by remember { mutableStateOf("") }
    var incItem by remember { mutableStateOf("") }
    var incPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var incPhotoFileName by remember { mutableStateOf<String?>(null) }
    var incPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resolvingIncident by remember { mutableStateOf<com.sinorus.tradelite.core.network.IncidentDto?>(null) }
    var resolutionNote by remember { mutableStateOf("") }
    val incidentThumbnails = remember { mutableStateMapOf<Long, Bitmap?>() }
    var previewIncident by remember { mutableStateOf<com.sinorus.tradelite.core.network.IncidentDto?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewLoading by remember { mutableStateOf(false) }

    val incCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            incPhotoBytes = baos.toByteArray()
            incPhotoFileName = "incident_${System.currentTimeMillis()}.jpg"
            incPhotoBitmap = bitmap
        }
    }
    val incCameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) incCameraLauncher.launch(null)
    }
    val incGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val rawBytes = stream.readBytes()
                    if (rawBytes.isNotEmpty()) {
                        val sampled = decodeSampledBitmap(rawBytes, maxDim = 1600)
                        val uploadBytes = if (sampled != null && rawBytes.size > 1_500_000) {
                            val baos = ByteArrayOutputStream()
                            sampled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                            baos.toByteArray()
                        } else {
                            rawBytes
                        }
                        incPhotoBytes = uploadBytes
                        incPhotoFileName = "incident_${System.currentTimeMillis()}.jpg"
                        incPhotoBitmap = sampled
                    }
                }
            }
        }
    }

    previewIncident?.let { inc ->
        AlertDialog(
            onDismissRequest = {
                previewIncident = null
                previewBitmap = null
                previewLoading = false
            },
            containerColor = CardWhite,
            title = {
                Text(
                    text = pickByLang(currentLang, "现场照片凭证", "Фото-подтверждение", "Photo Evidence"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = localizedIncidentType(inc.incidentType),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusRed
                    )
                    when {
                        previewLoading -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = BrandBlue)
                            }
                        }
                        previewBitmap != null -> {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 420.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        else -> {
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "无法加载图片，请检查网络或确认该凭证为有效图片链接",
                                    "Не удалось загрузить изображение. Проверьте сеть или ссылку",
                                    "Unable to load image. Check network or photo URL"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    previewIncident = null
                    previewBitmap = null
                    previewLoading = false
                }) {
                    Text(pickByLang(currentLang, "关闭", "Закрыть", "Close"))
                }
            }
        )
    }

    resolvingIncident?.let { inc ->
        val quickNotes = listOf(
            pickByLang(currentLang, "双方已确认补发/折让方案", "Стороны согласовали доотгрузку / скидку", "Replacement/discount agreed"),
            pickByLang(currentLang, "已补充单证并完成放行", "Документы дополнены, выпуск выполнен", "Docs completed and cleared"),
            pickByLang(currentLang, "物流已恢复并更新预计到达", "Доставка возобновлена, ETA обновлён", "Transit resumed with updated ETA")
        )
        AlertDialog(
            onDismissRequest = {
                resolvingIncident = null
                resolutionNote = ""
            },
            title = {
                Text(
                    text = pickByLang(currentLang, "确认解决异常", "Закрыть инцидент", "Resolve Incident"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = localizedIncidentType(inc.incidentType),
                        color = StatusRed,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = pickByLang(currentLang, "快捷结论：", "Быстрый итог:", "Quick conclusions:"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickNotes.forEach { note ->
                            AssistChip(
                                onClick = { resolutionNote = note },
                                label = {
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = resolutionNote,
                        onValueChange = { resolutionNote = it },
                        label = { Text(pickByLang(currentLang, "处理结论", "Итог решения", "Resolution note")) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    resolvingIncident = null
                    resolutionNote = ""
                }) {
                    Text(pickByLang(currentLang, "取消", "Отмена", "Cancel"))
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateIncidentStatus(
                        incidentId = inc.id,
                        status = "resolved",
                        resolutionNote = resolutionNote.trim()
                    )
                    resolvingIncident = null
                    resolutionNote = ""
                }) {
                    Text(pickByLang(currentLang, "确认结案", "Подтвердить", "Resolve"))
                }
            }
        )
    }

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
                    Text(pickByLang(currentLang, "取消", "Отмена", "Cancel"))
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = {
                if (activeTab == 1 && cameFromStageShortcut) {
                    activeTab = 0
                    cameFromStageShortcut = false
                } else {
                    onBack()
                }
            }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain)
            }
            Text(
                text = activeOrder?.let { "${it.number} · ${localizedStatus(it.status)}" } ?: stringResource(R.string.order_detail_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        state.bannerMessage?.let { rawMsg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pickBilingualMessage(currentLang, rawMsg), color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("✕", color = StatusGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        state.errorMessage?.let { err ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusRedSoft,
                modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("✕", color = StatusRed, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        activeOrder?.let { ord ->
            val totalStages = ord.stages.size.coerceAtLeast(1)
            val doneStages = ord.stages.count { it.status == "completed" }
            val progress = doneStages.toFloat() / totalStages.toFloat()
            val itemQtyText = if (!ord.requestQty.isNullOrBlank()) " · ${formatQtyDisplay(ord.requestQty)} ${localizedUnit(currentLang, ord.requestUnit)}" else ""
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val baseOrderTitle = pickTranslatedTitle(currentLang, ord.requestTitle, ord.requestTitleTranslated, ord.number)
                    val displayTitle = state.dynamicTranslations["$currentLang|${baseOrderTitle.trim()}"] ?: baseOrderTitle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$displayTitle$itemQtyText",
                            fontWeight = FontWeight.Bold,
                            color = TextMain,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!ord.signedAt.isNullOrBlank() || state.lastSignatureSha256 != null) {
                            Surface(
                                onClick = { showContractDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                color = StatusGreenSoft
                            ) {
                                Text(
                                    text = pickByLang(currentLang, "已电子签约 ▾", "Подписано ▾", "Signed ▾"),
                                    color = StatusGreen,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    if (showContractDialog) {
                        AlertDialog(
                            onDismissRequest = { showContractDialog = false },
                            title = {
                                Text(
                                    pickByLang(currentLang, "电子签约与外贸合同凭证", "Электронная подпись и контракт", "E-Signature & Contract"),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${pickByLang(currentLang, "订单编号", "Заказ", "Order")}: ${ord.number}", fontWeight = FontWeight.SemiBold)
                                    Text("${pickByLang(currentLang, "买方", "Покупатель", "Buyer")}: ${pickByLang(currentLang, ord.buyerCompanyCn, ord.buyerCompanyRu)}", style = MaterialTheme.typography.bodySmall)
                                    Text("${pickByLang(currentLang, "卖方", "Поставщик", "Supplier")}: ${pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu)}", style = MaterialTheme.typography.bodySmall)
                                    if (canCommercial) {
                                        Text("${pickByLang(currentLang, "合同金额", "Сумма", "Amount")}: ${formatOrderAmount(ord.totalAmount, ord.currency)}", style = MaterialTheme.typography.bodySmall, color = BrandBlue, fontWeight = FontWeight.SemiBold)
                                    }
                                    ord.signedAt?.takeIf { it.isNotBlank() }?.let { ts ->
                                        Text("${pickByLang(currentLang, "签约时间", "Дата подписи", "Signed at")}: ${ts.take(19).replace('T', ' ')}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                    state.lastSignatureSha256?.let { sig ->
                                        Text("SHA-256: ${sig.take(16)}…", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    showContractDialog = false
                                    viewModel.selectDocOrder(ord.id)
                                    onNavigate(Routes.DOCUMENTS)
                                }) {
                                    Text(pickByLang(currentLang, "查看外贸合同单证", "Открыть контракт", "View Contract Doc"))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showContractDialog = false }) {
                                    Text(pickByLang(currentLang, "关闭", "Закрыть", "Close"))
                                }
                            }
                        )
                    }
                    Text(
                        text = stringResource(R.string.order_supplier_label, pickByLang(currentLang, ord.supplierCompanyCn, ord.supplierCompanyRu)),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    if (canCommercial) {
                        Text(
                            text = formatOrderAmount(ord.totalAmount, ord.currency),
                            color = BrandBlue,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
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
                }
            }
        }

        // Quick action chips (deduplicated: docs are directly in Tab 2 below)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (roleCode in setOf("supplier", "logistics", "customs")) {
                AssistChip(
                    onClick = { onNavigate(Routes.SCANNER) },
                    leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.order_chip_scan), maxLines = 1) }
                )
            }
            AssistChip(
                onClick = { onNavigate(Routes.TRACKING) },
                leadingIcon = { Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.order_chip_track), maxLines = 1) }
            )
            if (canCommercial) {
                AssistChip(
                    onClick = {
                        viewModel.selectPaymentOrder(activeOrder?.id)
                        onNavigate(Routes.PAYMENTS)
                    },
                    leadingIcon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.order_chip_pay), maxLines = 1) }
                )
            }
        }

        val orderShipments = activeOrder?.let { o -> state.shipments.filter { it.order == o.id } }.orEmpty()
        val orderDocs = activeOrder?.let { o -> state.documents.filter { it.order == o.id } }.orEmpty()
        val orderIncidents = activeOrder?.let { o -> state.incidents.filter { it.order == o.id } }.orEmpty()
        val orderMsgs = activeOrder?.let { o -> state.threads.filter { it.order == o.id }.flatMap { it.messages } }.orEmpty()

        // FR-017: 5-Tab Workspace with live item counts
        val tabTitles = listOf(
            stringResource(R.string.order_tab_stages),
            formatTabLabel(stringResource(R.string.order_tab_shipments), orderShipments.size),
            formatTabLabel(stringResource(R.string.order_tab_docs), orderDocs.size),
            formatTabLabel(stringResource(R.string.order_tab_incidents), orderIncidents.size),
            formatTabLabel(stringResource(R.string.order_tab_chat), orderMsgs.size)
        )
        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 4.dp) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = activeTab == idx,
                    onClick = {
                        activeTab = idx
                        if (idx == 0) cameFromStageShortcut = false
                    },
                    text = { Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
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
                    // Tab 0: Stages (FR-018 with Canonical 1->7 Ordering + Sequential Unlock + Closed-Loop Preconditions)
                    val stageOrder = mapOf(
                        "RFQ_CONFIRMED" to 1,
                        "PRODUCTION" to 2,
                        "PACKAGING" to 3,
                        "DISPATCHED" to 4,
                        "CUSTOMS" to 5,
                        "DELIVERED" to 6,
                        "SETTLED" to 7
                    )
                    val orderedStages = activeOrder.stages.sortedBy { stageOrder[it.stageCode] ?: 99 }
                    val hasShipment = orderShipments.isNotEmpty()
                    val requiredTypeIds = state.documentTypes.filter { it.isRequired }.map { it.id }.toSet()
                    val verifiedTypeIds = orderDocs.filter { it.status == "verified" }.map { it.type }.toSet()
                    val allCustomsDocsVerified = if (requiredTypeIds.isNotEmpty()) {
                        requiredTypeIds.all { it in verifiedTypeIds }
                    } else {
                        orderDocs.count { it.status == "verified" } >= 4
                    }
                    val hasConfirmedPayment = state.payments.any { it.order == activeOrder.id && it.status == "confirmed" }
                    var allPrevDone = true
                    orderedStages.forEach { st ->
                        val isDone = st.status == "completed"
                        val isCurrentStep = !isDone && allPrevDone
                        val isRoleAllowed = roleCode in (STAGE_ALLOWED_ROLES[st.stageCode] ?: setOf("supplier", "logistics", "admin"))
                        val canComplete = isCurrentStep && isRoleAllowed
                        val ownerText = stageOwnerLabel(st.stageCode, currentLang)
                        val needsShipment = st.stageCode == "DISPATCHED" && !hasShipment
                        val needsCustomsVerify = st.stageCode == "CUSTOMS" && !allCustomsDocsVerified
                        val needsPaymentConfirm = st.stageCode == "SETTLED" && !hasConfirmedPayment
                        if (!isDone) allPrevDone = false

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
                                    if (!isDone) {
                                        Text(
                                            text = pickByLang(currentLang, "负责方：$ownerText", "Ответственный: $ownerText", "Owner: $ownerText"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrentStep) BrandBlue else TextMuted
                                        )
                                        if (isCurrentStep && needsShipment) {
                                            Text(
                                                text = pickByLang(currentLang, "需先在「发运批次」录入运单", "Сначала добавьте отгрузку", "Add a shipment batch first"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusAmber
                                            )
                                        } else if (isCurrentStep && needsCustomsVerify) {
                                            Text(
                                                text = pickByLang(currentLang, "需先在「单证」中核验通过全部必需单证", "Сначала проверьте обязательные документы", "Verify all required docs first"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusAmber
                                            )
                                        } else if (isCurrentStep && needsPaymentConfirm) {
                                            Text(
                                                text = pickByLang(currentLang, "需先由财务核销确认款项", "Требуется подтверждение оплаты", "Awaiting payment confirmation"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusAmber
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                if (isDone) {
                                    PillBadge(localizedStatus(st.status), StatusGreenSoft, StatusGreen)
                                } else if (canComplete && needsShipment) {
                                    Surface(
                                        onClick = {
                                            cameFromStageShortcut = true
                                            activeTab = 1
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = BrandBlueSoft
                                    ) {
                                        Text(
                                            text = pickByLang(currentLang, "去录发运 →", "Отгрузка →", "Add Batch →"),
                                            color = BrandBlue,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                } else if (canComplete && needsCustomsVerify) {
                                    Surface(
                                        onClick = {
                                            viewModel.selectDocOrder(activeOrder.id)
                                            onNavigate(Routes.DOCUMENTS)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = BrandBlueSoft
                                    ) {
                                        Text(
                                            text = pickByLang(currentLang, "去核验单证 →", "К документам →", "Verify Docs →"),
                                            color = BrandBlue,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                } else if (canComplete && needsPaymentConfirm) {
                                    if (roleCode in setOf("finance", "admin")) {
                                        Surface(
                                            onClick = {
                                                viewModel.selectPaymentOrder(activeOrder.id)
                                                onNavigate(Routes.PAYMENTS)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = BrandBlueSoft
                                        ) {
                                            Text(
                                                text = pickByLang(currentLang, "去核销 →", "К оплате →", "Confirm Pay →"),
                                                color = BrandBlue,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    } else {
                                        PillBadge(
                                            pickByLang(currentLang, "待财务核销", "Ждёт финансов", "Awaiting Finance"),
                                            StatusAmberSoft,
                                            StatusAmber
                                        )
                                    }
                                } else if (canComplete) {
                                    Button(onClick = {
                                        stageDate = LocalDate.now().toString()
                                        pendingStageCode = st.stageCode
                                    }) {
                                        Text(stringResource(R.string.stage_complete_btn), style = MaterialTheme.typography.labelSmall)
                                    }
                                } else if (isCurrentStep) {
                                    PillBadge(
                                        pickByLang(currentLang, "待处理", "В ожидании", "Awaiting"),
                                        StatusAmberSoft,
                                        StatusAmber
                                    )
                                } else {
                                    PillBadge(
                                        pickByLang(currentLang, "待前置完成", "Ожидает этапа", "Locked"),
                                        PageBg,
                                        TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Tab 1: Batch Shipments (FR-019 / UC-06)
                    if (cameFromStageShortcut) {
                        Surface(
                            onClick = {
                                activeTab = 0
                                cameFromStageShortcut = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = BrandBlueSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "← 返回「阶段」页（录完批次后将自动返回）",
                                        "← Вернуться к этапам (автовозврат после сохранения)",
                                        "← Back to Stages (auto-returns after dispatch)"
                                    ),
                                    color = BrandBlue,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Role handoff & Russian arrival batch identification guide
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PageBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = pickByLang(
                                currentLang,
                                "跨境接力说明：中国供应商登记工厂出货交接，跨境物流商承运并绑定国际运单。每批生成唯一编号（第1批/第2批 + SHP 码 + 箱唛/CMR），俄方清关与仓库扫码即可精准区分批次。",
                                "Эстафета доставки: поставщик фиксирует выдачу с фабрики, логист оформляет международный рейс. Каждая партия имеет номер (Партия 1/2 + код SHP + CMR) для точной идентификации на складе в РФ.",
                                "Cross-border handoff: supplier logs factory handoff, carrier binds international waybill. Each batch carries a unique Batch 1/2 + SHP barcode + CMR mark for Russian warehouse identification."
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    if (canCommercial && orderShipments.any { it.freightCost.isNotBlank() }) {
                        val totalsByCur = orderShipments
                            .mapNotNull { s -> s.freightCost.toDoubleOrNull()?.let { s.freightCurrency to it } }
                            .groupBy({ it.first }, { it.second })
                            .map { (cur, vals) -> "${formatOrderAmount(vals.sum().toString(), cur)}" }
                        if (totalsByCur.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusAmberSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "本单累计运费（$orderIncoterms）：${totalsByCur.joinToString(" + ")}",
                                        "Итого фрахт ($orderIncoterms): ${totalsByCur.joinToString(" + ")}",
                                        "Total Freight ($orderIncoterms): ${totalsByCur.joinToString(" + ")}"
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusAmber
                                )
                            }
                        }
                    }

                    // PM Dispatch Ledger: cumulative shipped qty vs order total + over-shipment alert
                    val orderTargetQty = activeOrder.requestQty?.toDoubleOrNull() ?: 0.0
                    val qtyNumberRegex = remember { Regex("\\d+(\\.\\d+)?") }
                    val cumulativeShippedQty = orderShipments.sumOf { shp ->
                        qtyNumberRegex.find(shp.shippedQty)?.value?.toDoubleOrNull() ?: 0.0
                    }
                    val unitLabel = localizedUnit(currentLang, activeOrder.requestUnit)
                    if (orderTargetQty > 0.0 && orderShipments.isNotEmpty()) {
                        val isOverShipped = cumulativeShippedQty > orderTargetQty + 0.001
                        val remainingQty = (orderTargetQty - cumulativeShippedQty).coerceAtLeast(0.0)
                        val fmtNum: (Double) -> String = { v -> if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v) }
                        val bgColor = when {
                            isOverShipped -> StatusRedSoft
                            remainingQty <= 0.001 -> StatusGreenSoft
                            else -> BrandBlueSoft
                        }
                        val fgColor = when {
                            isOverShipped -> StatusRed
                            remainingQty <= 0.001 -> StatusGreen
                            else -> BrandBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bgColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (isOverShipped) {
                                        pickByLang(
                                            currentLang,
                                            "⚠ 超发预警：累计已录 ${fmtNum(cumulativeShippedQty)} $unitLabel，超出订单总量 ${fmtNum(orderTargetQty)} $unitLabel（共 ${orderShipments.size} 批），请核对是否重复录单",
                                            "⚠ Переотгрузка: ${fmtNum(cumulativeShippedQty)} из ${fmtNum(orderTargetQty)} $unitLabel (${orderShipments.size} парт.) — проверьте дубли",
                                            "⚠ Over-dispatched: ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel (${orderShipments.size} batches)"
                                        )
                                    } else if (remainingQty <= 0.001) {
                                        pickByLang(
                                            currentLang,
                                            "✓ 发运数量已齐：累计 ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel（共 ${orderShipments.size} 批）",
                                            "✓ Отгружено полностью: ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel (${orderShipments.size} парт.)",
                                            "✓ Fully dispatched: ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel (${orderShipments.size} batches)"
                                        )
                                    } else {
                                        pickByLang(
                                            currentLang,
                                            "发运进度：已发 ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel · 剩余待发 ${fmtNum(remainingQty)} $unitLabel（共 ${orderShipments.size} 批）",
                                            "Отгрузка: ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel · Остаток: ${fmtNum(remainingQty)} $unitLabel",
                                            "Dispatched: ${fmtNum(cumulativeShippedQty)} / ${fmtNum(orderTargetQty)} $unitLabel · Remaining: ${fmtNum(remainingQty)} $unitLabel"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fgColor
                                )
                            }
                        }
                    }

                    if (orderShipments.isEmpty()) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = pickByLang(currentLang, "暂无发运批次记录", "Отгрузок пока нет", "No shipments yet"),
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    } else {
                        val sortedShipments = orderShipments.sortedBy { it.batchIndex }
                        sortedShipments.forEach { shp ->
                            val orgCarrierCn = shp.carrierNameCn?.takeIf { it.isNotBlank() }
                                ?: state.organizations.firstOrNull { it.nameRu.equals(shp.carrierNameRu, ignoreCase = true) }?.nameCn
                            val carrier = localizeOrderCarrier(shp.carrierNameRu, currentLang, orgCarrierCn)
                            val totalB = shp.totalBatches.coerceAtLeast(sortedShipments.size)
                            val batchTag = pickByLang(
                                currentLang,
                                "第 ${shp.batchIndex} 批（共 $totalB 批）",
                                "Партия ${shp.batchIndex} из $totalB",
                                "Batch ${shp.batchIndex} of $totalB"
                            )
                            val modeLabel = localizedTransportMode(shp.transportMode, currentLang)
                            CleanWhiteCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onNavigate(Routes.TRACKING) }
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PillBadge(batchTag, BrandBlueSoft, BrandBlue)
                                            Text(shp.number, fontWeight = FontWeight.Bold, color = BrandBlue)
                                        }
                                        PillBadge(localizedStatus(shp.status), StatusGreenSoft, StatusGreen)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PillBadge(modeLabel, PageBg, TextMain)
                                        if (canCommercial && shp.freightCost.isNotBlank()) {
                                            PillBadge(
                                                "${formatOrderAmount(shp.freightCost, shp.freightCurrency)} · ${localizedFreightPayer(shp.freightPayer, currentLang)}",
                                                StatusAmberSoft,
                                                StatusAmber
                                            )
                                        }
                                    }
                                    val qtyAndDoc = buildList {
                                        if (shp.shippedQty.isNotBlank()) {
                                            val cleanQty = localizeTrackingLocation(currentLang, shp.shippedQty)
                                            add(pickByLang(currentLang, "实发：$cleanQty", "Кол-во: $cleanQty", "Qty: $cleanQty"))
                                        }
                                        if (shp.docRef.isNotBlank()) {
                                            add(pickByLang(currentLang, "单证/箱唛：${shp.docRef}", "Док/Маркировка: ${shp.docRef}", "Doc/Mark: ${shp.docRef}"))
                                        }
                                    }
                                    if (qtyAndDoc.isNotEmpty()) {
                                        Text(
                                            text = qtyAndDoc.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = TextMain
                                        )
                                    }
                                    val trackingDisplay = shp.trackingNo?.takeIf { it.isNotBlank() }
                                        ?: pickByLang(currentLang, "待绑定", "не указан", "Pending")
                                    Text(
                                        text = "$carrier · ${pickByLang(currentLang, "载具/柜号", "ТС/Конт.", "Vehicle")}: ${shp.vehicleNo?.ifBlank { "—" } ?: "—"} · ${pickByLang(currentLang, "运单", "Трек", "Track")}: $trackingDisplay",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    if (shp.latestLocation.isNotBlank()) {
                                        val cleanLatest = localizeTrackingLocation(currentLang, shp.latestLocation)
                                        Text(
                                            text = pickByLang(currentLang, "最新节点：$cleanLatest", "Последний статус: $cleanLatest", "Latest: $cleanLatest"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusGreen
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AssistChip(
                                            onClick = { onNavigate(Routes.TRACKING) },
                                            leadingIcon = { Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                            label = { Text(pickByLang(currentLang, "查物流轨迹", "Трекинг", "Track"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        if (roleCode in setOf("supplier", "logistics", "customs")) {
                                            AssistChip(
                                                onClick = { onNavigate(Routes.SCANNER) },
                                                leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                label = { Text(pickByLang(currentLang, "俄仓/口岸扫码核验", "Скан партии", "Scan Batch"), style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val isOrderClosed = activeOrder.status.uppercase() in setOf("DELIVERED", "SETTLED", "COMPLETED", "CANCELLED")
                    if (roleCode in setOf("supplier", "logistics", "admin") && !isOrderClosed) {
                        val canSubmitShipment = !state.isLoading &&
                            shipQty.isNotBlank() &&
                            shipDate.isNotBlank() &&
                            shipVehicle.isNotBlank()
                        val nextBatchNo = orderShipments.size + 1
                        val modeOptions = listOf(
                            "truck" to pickByLang(currentLang, "🚛 汽运 (CMR)", "🚛 Авто (CMR)", "🚛 Truck (CMR)"),
                            "rail" to pickByLang(currentLang, "🚂 铁路 (SMGS)", "🚂 Ж/Д (SMGS)", "🚂 Rail (SMGS)"),
                            "sea" to pickByLang(currentLang, "🚢 海运 (B/L)", "🚢 Море (B/L)", "🚢 Sea (B/L)"),
                            "air" to pickByLang(currentLang, "✈️ 空运 (AWB)", "✈️ Авиа (AWB)", "✈️ Air (AWB)")
                        )
                        val vehicleLabel = when (shipMode) {
                            "rail" -> pickByLang(currentLang, "集装箱号 / 班列车次", "Контейнер / Поезд", "Container / Train No.")
                            "sea" -> pickByLang(currentLang, "集装箱号 / 船名航次", "Контейнер / Судно", "Container / Vessel")
                            "air" -> pickByLang(currentLang, "航班号 / 主运单号", "Рейс / Мастер AWB", "Flight / Master AWB")
                            else -> stringResource(R.string.shipment_vehicle_label)
                        }
                        val docLabel = when (shipMode) {
                            "rail" -> pickByLang(currentLang, "随货单证号（SMGS 铁路运单 / 箱唛）", "Номер SMGS / маркировка", "SMGS Waybill / Mark")
                            "sea" -> pickByLang(currentLang, "随货单证号（B/L 海运提单 / 箱唛）", "Коносамент B/L / маркировка", "Bill of Lading (B/L) / Mark")
                            "air" -> pickByLang(currentLang, "随货单证号（AWB 空运单 / 箱唛）", "Авианакладная AWB", "Air Waybill (AWB) / Mark")
                            else -> stringResource(R.string.shipment_doc_ref_label)
                        }
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "录入第 $nextBatchNo 批发运（已录 ${orderShipments.size} 批）",
                                        "Новая отгрузка · Партия $nextBatchNo",
                                        "Add Dispatch Batch $nextBatchNo"
                                    ),
                                    color = BrandBlue,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (roleCode == "supplier") {
                                        pickByLang(
                                            currentLang,
                                            "供应商出厂交接：选择交通工具、填好数量与运费，系统自动通知跨境物流商提货",
                                            "Выдача с фабрики: выберите транспорт, кол-во и фрахт — логист получит уведомление",
                                            "Factory handoff: pick transport mode, qty & freight; carrier will be notified"
                                        )
                                    } else {
                                        pickByLang(
                                            currentLang,
                                            "物流商干线提货：选择交通工具、填好载具号、运单号与运费，便于俄方按批核验",
                                            "Забор логистом: выберите транспорт, ТС, трек и фрахт для таможни РФ",
                                            "Carrier pickup: pick mode, vehicle, tracking & freight for RU customs"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = pickByLang(currentLang, "跨境交通工具", "Вид транспорта", "Transport Mode"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextMain
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    modeOptions.forEach { (code, label) ->
                                        FilterChip(
                                            selected = shipMode == code,
                                            onClick = {
                                                shipMode = code
                                                val yr = LocalDate.now().year
                                                shipVehicle = when (code) {
                                                    "rail" -> "MSCU-482910$nextBatchNo"
                                                    "sea" -> "COSU-719204$nextBatchNo"
                                                    "air" -> "SU-205-CARGO"
                                                    else -> "TRK-8821-CN"
                                                }
                                                shipDocRef = when (code) {
                                                    "rail" -> "SMGS-$yr-00$nextBatchNo"
                                                    "sea" -> "BL-$yr-00$nextBatchNo"
                                                    "air" -> "AWB-$yr-00$nextBatchNo"
                                                    else -> "CMR-$yr-0917"
                                                }
                                            },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                        )
                                    }
                                }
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
                                    label = { Text(vehicleLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shipTrackingNo,
                                    onValueChange = { shipTrackingNo = it },
                                    label = {
                                        Text(
                                            pickByLang(
                                                currentLang,
                                                "国际运单号 / 集装箱追踪号（选填，俄方核对）",
                                                "Международный трек-номер (опционально)",
                                                "Intl Tracking / Container No. (optional)"
                                            )
                                        )
                                    },
                                    placeholder = { Text("RU-CN-${LocalDate.now().year}-00$nextBatchNo") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = shipDocRef,
                                    onValueChange = { shipDocRef = it },
                                    label = { Text(docLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "本批运费与承担方（合同条款 $orderIncoterms · 默认${localizedFreightPayer(defaultFreightPayer, currentLang)}）",
                                        "Фрахт партии ($orderIncoterms · по умолч.: ${localizedFreightPayer(defaultFreightPayer, currentLang)})",
                                        "Batch Freight ($orderIncoterms · default: ${localizedFreightPayer(defaultFreightPayer, currentLang)})"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextMain
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("buyer", "supplier").forEach { payer ->
                                        FilterChip(
                                            selected = shipFreightPayer == payer,
                                            onClick = { shipFreightPayer = payer },
                                            label = { Text(localizedFreightPayer(payer, currentLang), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    listOf("CNY", "RUB").forEach { cur ->
                                        FilterChip(
                                            selected = shipFreightCurrency == cur,
                                            onClick = { shipFreightCurrency = cur },
                                            label = { Text(cur, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = shipFreightCost,
                                    onValueChange = { shipFreightCost = it },
                                    label = {
                                        Text(
                                            pickByLang(
                                                currentLang,
                                                "本批运费金额（$shipFreightCurrency，选填）",
                                                "Стоимость фрахта ($shipFreightCurrency, опц.)",
                                                "Freight Cost ($shipFreightCurrency, optional)"
                                            )
                                        )
                                    },
                                    placeholder = { Text(if (shipMode == "air") "18500" else if (shipMode == "rail") "6200" else "4800") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (shipFreightCost.trim().toDoubleOrNull()?.let { it > 0.0 } == true) {
                                    FilterChip(
                                        selected = shipCreateFreightInvoice,
                                        onClick = { shipCreateFreightInvoice = !shipCreateFreightInvoice },
                                        label = {
                                            Text(
                                                pickByLang(
                                                    currentLang,
                                                    if (shipCreateFreightInvoice) "✓ 同步在财务结算生成运费单 (FRT)" else "同步在财务结算生成运费单 (FRT)",
                                                    if (shipCreateFreightInvoice) "✓ Создать счёт за фрахт (FRT)" else "Создать счёт за фрахт (FRT)",
                                                    if (shipCreateFreightInvoice) "✓ Create freight invoice (FRT)" else "Create freight invoice (FRT)"
                                                ),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                                Button(
                                    enabled = canSubmitShipment,
                                    onClick = {
                                        val shouldReturnToStages = cameFromStageShortcut
                                        viewModel.createShipment(
                                            orderId = activeOrder.id,
                                            vehicleNo = shipVehicle.trim(),
                                            trackingNo = shipTrackingNo.trim().ifBlank { null },
                                            departureDate = shipDate.trim(),
                                            shippedQty = shipQty.trim(),
                                            docRef = shipDocRef.trim(),
                                            transportMode = shipMode,
                                            freightCost = shipFreightCost.trim(),
                                            freightCurrency = shipFreightCurrency,
                                            freightPayer = shipFreightPayer,
                                            createFreightInvoice = shipCreateFreightInvoice,
                                            onSuccess = {
                                                if (shouldReturnToStages) {
                                                    activeTab = 0
                                                    cameFromStageShortcut = false
                                                }
                                            }
                                        )
                                        shipQty = ""
                                        shipTrackingNo = ""
                                        shipFreightCost = ""
                                        shipCreateFreightInvoice = false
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
                    // Tab 2: Linked Customs Documents (no raw SHA-256 hash)
                    if (orderDocs.isEmpty()) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = pickByLang(currentLang, "该订单暂未上传报关单证", "Документы по заказу ещё не загружены", "No documents uploaded yet"),
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    } else {
                        orderDocs.forEach { doc ->
                            val metaParts = buildList {
                                if (doc.sizeKb > 0) add("${doc.sizeKb} KB")
                                doc.expiresAt?.takeIf { it.isNotBlank() }?.let { exp ->
                                    add(pickByLang(currentLang, "有效期至 $exp", "Годен до $exp", "Exp: $exp"))
                                }
                            }
                            CleanWhiteCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    viewModel.selectDocOrder(activeOrder.id)
                                    onNavigate(Routes.DOCUMENTS)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(pickByLang(currentLang, doc.typeNameCn, doc.typeNameRu, doc.typeCode ?: "DOC"), fontWeight = FontWeight.Bold, color = TextMain)
                                        if (metaParts.isNotEmpty()) {
                                            Text(metaParts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        if (doc.isExpiringSoon && doc.daysUntilExpiry != null) {
                                            Text(
                                                text = pickByLang(currentLang, "剩余 ${doc.daysUntilExpiry} 天到期", "Осталось ${doc.daysUntilExpiry} дн.", "${doc.daysUntilExpiry}d left"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusAmber,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    PillBadge(localizedStatus(doc.status), if (doc.status == "verified") StatusGreenSoft else StatusAmberSoft, if (doc.status == "verified") StatusGreen else StatusAmber)
                                }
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
                        Text(pickByLang(currentLang, "进入单证中心管理全部单证", "Открыть центр документов", "Manage All Documents"))
                    }
                }
                3 -> {
                    // Tab 3: Redesigned Order Incidents Workspace
                    val canHandleInc = roleCode in setOf("buyer", "supplier", "logistics", "customs", "admin")
                    val canResolveInc = roleCode in setOf("buyer", "admin")
                    val openIncCount = orderIncidents.count { it.status.lowercase() in setOf("open", "in_progress") }
                    val resolvedIncCount = orderIncidents.size - openIncCount

                    val sortedIncidents = remember(orderIncidents) {
                        orderIncidents.sortedWith(
                            compareBy<com.sinorus.tradelite.core.network.IncidentDto> {
                                when (it.status.lowercase()) {
                                    "open" -> 0
                                    "in_progress" -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.createdAt.orEmpty() }
                        )
                    }
                    val filteredIncidents = remember(sortedIncidents, incidentFilter) {
                        when (incidentFilter) {
                            "open" -> sortedIncidents.filter { it.status.lowercase() in setOf("open", "in_progress") }
                            "resolved" -> sortedIncidents.filter { it.status.lowercase() !in setOf("open", "in_progress") }
                            else -> sortedIncidents
                        }
                    }
                    val visibleIncidents = if (showAllIncidents) filteredIncidents else filteredIncidents.take(5)

                    val localizedIncTexts = remember(visibleIncidents, currentLang) {
                        visibleIncidents.map { inc -> localizeIncidentText(currentLang, inc.description) }
                    }
                    LaunchedEffect(localizedIncTexts, currentLang) {
                        viewModel.ensureDynamicTranslations(localizedIncTexts, currentLang)
                    }
                    LaunchedEffect(visibleIncidents, baseUrl, session?.accessToken) {
                        val token = session?.accessToken
                        visibleIncidents.forEach { inc ->
                            if (inc.photoUrl.isNotBlank() && !incidentThumbnails.containsKey(inc.id)) {
                                launch {
                                    val bmp = loadOrCacheIncidentImage(
                                        context = context,
                                        incidentId = inc.id,
                                        rawUrl = inc.photoUrl,
                                        baseUrl = baseUrl,
                                        token = token
                                    )
                                    incidentThumbnails[inc.id] = bmp
                                }
                            }
                        }
                    }

                    // Top Summary & Primary "+ Report Incident" Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (orderIncidents.isEmpty()) {
                                pickByLang(currentLang, "暂无异常记录", "Инцидентов нет", "No incidents")
                            } else {
                                pickByLang(
                                    currentLang,
                                    "待处理 $openIncCount · 已解决 $resolvedIncCount",
                                    "Открыто: $openIncCount · Решено: $resolvedIncCount",
                                    "$openIncCount open · $resolvedIncCount resolved"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (openIncCount > 0) StatusRed else TextMuted,
                            modifier = Modifier.weight(1f)
                        )
                        if (canHandleInc) {
                            Button(
                                onClick = { showIncidentForm = !showIncidentForm },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (showIncidentForm) TextMuted else StatusRed,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (showIncidentForm) Icons.Outlined.Close else Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (showIncidentForm) {
                                        pickByLang(currentLang, "收起", "Скрыть", "Close")
                                    } else {
                                        pickByLang(currentLang, "上报异常", "Сообщить", "Report")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Collapsible Report Form at the TOP
                    if (canHandleInc) {
                        AnimatedVisibility(visible = showIncidentForm) {
                            val quickTemplates = remember(incType, currentLang) {
                                when (incType) {
                                    "delay" -> listOf(
                                        pickByLang(currentLang, "发运延误，请确认新预计到达时间", "Задержка отгрузки, уточните новый ETA", "Dispatch delayed, please confirm new ETA"),
                                        pickByLang(currentLang, "干线车辆故障需换装，预计晚到 1-2 天", "Поломка ТС, задержка 1–2 дня", "Vehicle issue, est. 1–2 days delay")
                                    )
                                    "damage" -> listOf(
                                        pickByLang(currentLang, "外箱受潮破损，已拍照留证", "Упаковка повреждена от влаги, фото приложено", "Outer carton damp/damaged, photo attached"),
                                        pickByLang(currentLang, "托盘挤压变形，部分货物需核检", "Деформация поддона, нужна проверка товара", "Pallet crushed, cargo inspection needed")
                                    )
                                    "customs_hold" -> listOf(
                                        pickByLang(currentLang, "口岸抽检滞留，待补充说明材料", "Задержка при досмотре на КПП", "Held for customs inspection"),
                                        pickByLang(currentLang, "HS 编码需复核，请提供详细规格书", "Требуется уточнение кода ТН ВЭД", "HS code review required, send specs")
                                    )
                                    "documents" -> listOf(
                                        pickByLang(currentLang, "商业发票金额与装箱单不一致", "Расхождение суммы инвойса и упаковочного листа", "Invoice total mismatches packing list"),
                                        pickByLang(currentLang, "原产地证书临期或缺失，请尽快补传", "Сертификат происхождения отсутствует / истекает", "Certificate of origin missing or expiring")
                                    )
                                    else -> listOf(
                                        pickByLang(currentLang, "唛头/条码模糊无法扫描，需补贴标签", "Маркировка нечитаема, нужна перемаркировка", "Label unreadable, relabeling needed"),
                                        pickByLang(currentLang, "建议增加防潮缠膜加固后再跨境发运", "Рекомендуется усилить влагозащитную упаковку", "Add moisture-proof wrap before transit")
                                    )
                                }
                            }
                            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = pickByLang(currentLang, "上报异常事件", "Сообщить об инциденте", "Report Incident"),
                                        color = StatusRed,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )

                                    // FlowRow shows all 5 incident types cleanly with no clipping
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        listOf("delay", "damage", "customs_hold", "documents", "packaging_check").forEach { tp ->
                                            FilterChip(
                                                selected = incType == tp,
                                                onClick = { incType = tp },
                                                label = {
                                                    Text(
                                                        localizedIncidentType(tp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    // Context-aware quick description templates
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        quickTemplates.forEach { tpl ->
                                            AssistChip(
                                                onClick = { incDesc = tpl },
                                                label = {
                                                    Text(
                                                        text = tpl,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = incDesc,
                                        onValueChange = { incDesc = it },
                                        label = { Text(pickByLang(currentLang, "异常描述（必填）", "Описание проблемы (обяз.)", "Description (required)")) },
                                        placeholder = {
                                            Text(
                                                pickByLang(
                                                    currentLang,
                                                    "描述具体问题、涉及箱号/托盘号或口岸位置…",
                                                    "Опишите проблему, номер поддона или КПП…",
                                                    "Describe the issue, pallet #, or checkpoint…"
                                                ),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        },
                                        minLines = 3,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = incItem,
                                        onValueChange = { incItem = it },
                                        label = { Text(pickByLang(currentLang, "受影响商品（选填）", "Затронутый товар (необяз.)", "Affected item (optional)")) },
                                        placeholder = { Text(pickTranslatedTitle(currentLang, activeOrder.requestTitle, activeOrder.requestTitleTranslated, activeOrder.number)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Real Photo Evidence (Camera / Gallery)
                                    Text(
                                        text = pickByLang(currentLang, "现场照片凭证（选填）", "Фото-подтверждение (необяз.)", "Photo Evidence (optional)"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                                    incCameraLauncher.launch(null)
                                                } else {
                                                    incCameraPermLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                pickByLang(currentLang, "拍照取证", "Камера", "Camera"),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { incGalleryLauncher.launch("image/*") },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                pickByLang(currentLang, "相册选图", "Галерея", "Gallery"),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    val attachedBytes = incPhotoBytes
                                    if (attachedBytes != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PageBg,
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                incPhotoBitmap?.let { bmp ->
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = incPhotoFileName ?: "evidence.jpg",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = TextMain,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${(attachedBytes.size / 1024).coerceAtLeast(1)} KB",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        incPhotoBytes = null
                                                        incPhotoFileName = null
                                                        incPhotoBitmap = null
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Close, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val cleanDesc = incDesc.trim()
                                            if (cleanDesc.isNotEmpty()) {
                                                viewModel.reportIncident(
                                                    orderId = activeOrder.id,
                                                    incidentType = incType,
                                                    description = cleanDesc,
                                                    affectedItem = incItem.ifBlank { pickTranslatedTitle(currentLang, activeOrder.requestTitle, activeOrder.requestTitleTranslated, activeOrder.number) },
                                                    photoBytes = incPhotoBytes,
                                                    photoFileName = incPhotoFileName
                                                )
                                                incDesc = ""
                                                incItem = ""
                                                incPhotoBytes = null
                                                incPhotoFileName = null
                                                incPhotoBitmap = null
                                                showIncidentForm = false
                                            }
                                        },
                                        enabled = incDesc.isNotBlank() && !state.isLoading,
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(44.dp)
                                    ) {
                                        Text(
                                            text = pickByLang(currentLang, "提交并通知相关方", "Отправить и уведомить", "Submit & Notify"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Filter Pills
                    if (orderIncidents.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "all" to pickByLang(currentLang, "全部 (${orderIncidents.size})", "Все (${orderIncidents.size})", "All (${orderIncidents.size})"),
                                "open" to pickByLang(currentLang, "待处理 ($openIncCount)", "Открытые ($openIncCount)", "Open ($openIncCount)"),
                                "resolved" to pickByLang(currentLang, "已解决 ($resolvedIncCount)", "Решённые ($resolvedIncCount)", "Resolved ($resolvedIncCount)")
                            ).forEach { (key, label) ->
                                val selected = incidentFilter == key
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) BrandBlue else CardWhite,
                                    border = if (selected) null else BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            incidentFilter = key
                                            showAllIncidents = false
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else TextMuted,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (visibleIncidents.isEmpty()) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (orderIncidents.isEmpty()) {
                                    pickByLang(currentLang, "当前订单暂无异常记录", "Инцидентов по заказу нет", "No incidents reported")
                                } else {
                                    pickByLang(currentLang, "当前筛选下暂无记录", "Нет инцидентов по фильтру", "No incidents in this filter")
                                },
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    } else {
                        visibleIncidents.forEachIndexed { idx, inc ->
                            val baseDesc = localizedIncTexts.getOrElse(idx) {
                                localizeIncidentText(currentLang, inc.description)
                            }
                            val shownDesc = state.dynamicTranslations["$currentLang|${baseDesc.trim()}"] ?: baseDesc
                            val incStatus = inc.status.lowercase()
                            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(localizedIncidentType(inc.incidentType), fontWeight = FontWeight.Bold, color = StatusRed)
                                        val (incBadgeBg, incBadgeFg) = when (incStatus) {
                                            "open" -> StatusRedSoft to StatusRed
                                            "in_progress" -> StatusAmberSoft to StatusAmber
                                            else -> StatusGreenSoft to StatusGreen
                                        }
                                        PillBadge(localizedIncidentStatus(currentLang, inc.status), incBadgeBg, incBadgeFg)
                                    }
                                    Text(shownDesc, style = MaterialTheme.typography.bodySmall, color = TextMain)
                                    if (inc.photoUrl.isNotBlank()) {
                                        val thumb = incidentThumbnails[inc.id]
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PageBg,
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    previewIncident = inc
                                                    val cached = incidentThumbnails[inc.id]
                                                    if (cached != null) {
                                                        previewBitmap = cached
                                                        previewLoading = false
                                                    } else {
                                                        previewBitmap = null
                                                        previewLoading = true
                                                        scope.launch {
                                                            val loaded = loadOrCacheIncidentImage(
                                                                context = context,
                                                                incidentId = inc.id,
                                                                rawUrl = inc.photoUrl,
                                                                baseUrl = baseUrl,
                                                                token = session?.accessToken
                                                            )
                                                            incidentThumbnails[inc.id] = loaded
                                                            if (previewIncident?.id == inc.id) {
                                                                previewBitmap = loaded
                                                                previewLoading = false
                                                            }
                                                        }
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (thumb != null) {
                                                    Image(
                                                        bitmap = thumb.asImageBitmap(),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(width = 96.dp, height = 72.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(width = 56.dp, height = 44.dp)
                                                            .clip(RoundedCornerShape(8.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.PhotoLibrary,
                                                            contentDescription = null,
                                                            tint = BrandBlue,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = pickByLang(
                                                        currentLang,
                                                        "查看照片凭证",
                                                        "Открыть фото",
                                                        "View photo"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = BrandBlue,
                                                    modifier = Modifier.padding(end = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text("${localizePersonName(currentLang, inc.reporterName ?: "—")} · ${(inc.createdAt ?: "").replace("T", " ").take(16)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    if (!inc.resolvedAt.isNullOrBlank()) {
                                        Text(
                                            text = "${pickByLang(currentLang, "已结案", "Закрыт", "Resolved")} · ${inc.resolvedAt.replace("T", " ").take(16)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusGreen
                                        )
                                    }
                                    if (incStatus in setOf("open", "in_progress") && (canHandleInc || canResolveInc)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (incStatus == "open" && canHandleInc) {
                                                OutlinedButton(
                                                    onClick = { viewModel.updateIncidentStatus(inc.id, "in_progress") },
                                                    enabled = !state.isLoading,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = pickByLang(currentLang, "开始处理", "В работу", "Start Handling"),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (canResolveInc) {
                                                Button(
                                                    onClick = {
                                                        resolvingIncident = inc
                                                        resolutionNote = ""
                                                    },
                                                    enabled = !state.isLoading,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = pickByLang(currentLang, "确认解决", "Решить", "Resolve"),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            } else if (incStatus == "in_progress") {
                                                Text(
                                                    text = pickByLang(
                                                        currentLang,
                                                        "协商处理中 · 待买方或管理员确认结案",
                                                        "В работе · ожидается закрытие покупателем или админом",
                                                        "In progress · awaiting buyer or admin resolution"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusAmber,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredIncidents.size > 5) {
                        Surface(
                            onClick = { showAllIncidents = !showAllIncidents },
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
                                    text = if (showAllIncidents) {
                                        pickByLang(currentLang, "收起历史异常 ▴", "Свернуть ▴", "Show less ▴")
                                    } else {
                                        pickByLang(
                                            currentLang,
                                            "展开其余 ${filteredIncidents.size - 5} 条历史异常 ▾",
                                            "Показать ещё ${filteredIncidents.size - 5} ▾",
                                            "Show ${filteredIncidents.size - 5} more ▾"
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
                else -> {
                    // Tab 4: Linked Bilingual Messages
                    val msgs = orderMsgs.takeLast(5)
                    LaunchedEffect(msgs) {
                        if (msgs.isNotEmpty()) {
                            viewModel.ensureMessageTranslations(msgs)
                        }
                    }
                    if (msgs.isEmpty()) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = pickByLang(currentLang, "该订单暂无沟通消息", "Сообщений по заказу пока нет", "No messages for this order yet"),
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    } else {
                        msgs.forEach { m ->
                            val serverTr = m.bodyTranslated?.trim().orEmpty()
                            val orig = m.bodyOriginal.trim()
                            val shownTr = when {
                                serverTr.isNotEmpty() && !serverTr.equals(orig, ignoreCase = true) && !serverTr.startsWith("[Auto ") -> serverTr
                                else -> state.clientTranslations[m.id]
                            }
                            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(localizePersonName(currentLang, m.senderName ?: "—"), fontWeight = FontWeight.Bold, color = BrandBlue, style = MaterialTheme.typography.labelMedium)
                                    Text(m.bodyOriginal, style = MaterialTheme.typography.bodySmall, color = TextMain)
                                    if (!shownTr.isNullOrBlank()) {
                                        Text(shownTr, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.openChatForOrder(state.selectedOrderId)
                            onNavigate(Routes.CHAT)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(pickByLang(currentLang, "进入双语会话", "Открыть чат по заказу", "Open Bilingual Chat"))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

internal fun formatTabLabel(base: String, count: Int): String =
    if (count > 0) "$base($count)" else base

internal fun formatOrderAmount(raw: String, currency: String): String {
    val num = raw.replace(",", "").trim().toDoubleOrNull()
    val formatted = if (num != null) {
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(num)
    } else raw
    return when (currency.uppercase()) {
        "CNY", "RMB" -> "¥$formatted"
        "RUB" -> "₽$formatted"
        "USD" -> "$$formatted"
        else -> "$formatted $currency"
    }
}

private fun localizeOrderCarrier(raw: String?, lang: String, cnFallback: String? = null): String {
    val name = raw?.trim().orEmpty()
    if (name.isBlank()) return "—"
    if (lang.startsWith("en", ignoreCase = true)) {
        return pickByLang("en", cnFallback, name, name)
    }
    if (lang.startsWith("zh", ignoreCase = true)) {
        if (!cnFallback.isNullOrBlank()) return cnFallback
        if (name.contains("ЕвразияТрансЛогистик")) return "欧亚跨境物流有限公司"
        if (name.contains("Хэйлунцзян")) return "黑龙江纺织有限公司"
        if (name.contains("Иу Хэнтун")) return "义乌恒通百货有限公司"
        if (name.contains("Шэньчжэнь")) return "深圳华创电子有限公司"
        if (name.contains("Харбин")) return "哈尔滨精密机电有限公司"
        if (name.contains("Владимир")) return "弗拉基米尔纺织进口有限公司"
    }
    return name
}

private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int = 1280): Bitmap? {
    if (bytes.isEmpty()) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null
        var sample = 1
        while (srcW / sample > maxDim || srcH / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }.getOrNull()
}

private suspend fun loadOrCacheIncidentImage(
    context: Context,
    incidentId: Long,
    rawUrl: String,
    baseUrl: String,
    token: String?
): Bitmap? = withContext(Dispatchers.IO) {
    val cleanRaw = rawUrl.trim()
    if (cleanRaw.isEmpty()) return@withContext null
    val cacheDir = File(context.filesDir, "incident_cache").apply { mkdirs() }
    val cacheFile = File(cacheDir, "inc_${incidentId}_${cleanRaw.hashCode()}.bin")
    if (cacheFile.exists() && cacheFile.length() > 0L) {
        val cachedBytes = runCatching { cacheFile.readBytes() }.getOrNull()
        if (cachedBytes != null) {
            decodeSampledBitmap(cachedBytes, maxDim = 1280)?.let { return@withContext it }
        }
    }

    val baseTrimmed = baseUrl.trimEnd('/')
    val baseUri = runCatching { URL(baseTrimmed) }.getOrNull()
    var fullUrl = if (cleanRaw.startsWith("http://", ignoreCase = true) || cleanRaw.startsWith("https://", ignoreCase = true)) {
        cleanRaw
    } else {
        "$baseTrimmed/${cleanRaw.trimStart('/')}"
    }
    val targetUri = runCatching { URL(fullUrl) }.getOrNull() ?: return@withContext null
    val sameHost = baseUri != null && targetUri.host.equals(baseUri.host, ignoreCase = true)
    if (sameHost && baseUri?.protocol.equals("https", ignoreCase = true) && targetUri.protocol.equals("http", ignoreCase = true)) {
        fullUrl = "https://" + fullUrl.removePrefix("http://")
    }

    runCatching {
        val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 10000
            instanceFollowRedirects = true
            if (sameHost && !token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
        if (conn.responseCode in 200..299) {
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isNotEmpty()) {
                runCatching { cacheFile.writeBytes(bytes) }
                return@withContext decodeSampledBitmap(bytes, maxDim = 1280)
            }
        }
        null
    }.getOrNull()
}

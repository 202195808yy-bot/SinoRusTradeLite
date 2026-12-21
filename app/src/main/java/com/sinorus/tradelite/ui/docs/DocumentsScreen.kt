package com.sinorus.tradelite.ui.docs

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.pickTranslatedTitle
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueBorder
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
import com.sinorus.tradelite.core.designsystem.StatusRedBorder
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.network.DocumentDto
import com.sinorus.tradelite.navigation.Routes
import com.sinorus.tradelite.ui.TradeAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private val UPLOAD_ROLES = setOf("buyer", "supplier", "logistics")
private val SCAN_ROLES = setOf("supplier", "logistics", "customs")

private val DOC_TYPE_UPLOAD_ROLES = mapOf(
    "CONTRACT" to setOf("supplier", "buyer"),
    "INVOICE" to setOf("supplier"),
    "PACKING" to setOf("supplier", "logistics"),
    "CERT_ORIG" to setOf("supplier")
)

private fun canRoleUploadDocType(roleCode: String, docTypeCode: String): Boolean {
    if (roleCode !in UPLOAD_ROLES) return false
    val allowed = DOC_TYPE_UPLOAD_ROLES[docTypeCode.uppercase()] ?: UPLOAD_ROLES
    return roleCode in allowed
}

private fun ownerLabelForDocType(docTypeCode: String, lang: String): String = when (docTypeCode.uppercase()) {
    "CONTRACT" -> pickByLang(lang, "由供应商/采购商上传", "Поставщик / Покупатель", "Supplier / Buyer")
    "INVOICE" -> pickByLang(lang, "由供应商上传", "Поставщик", "Supplier")
    "PACKING" -> pickByLang(lang, "由供应商/物流上传", "Поставщик / Логистика", "Supplier / Logistics")
    "CERT_ORIG" -> pickByLang(lang, "由供应商上传", "Поставщик", "Supplier")
    else -> pickByLang(lang, "由相关方上传", "Стороны сделки", "Trade parties")
}

private fun uploadHintForRole(roleCode: String, lang: String): String = when (roleCode) {
    "buyer" -> pickByLang(
        lang,
        "采购商仅负责上传双方签章的外贸合同回签件；发票、装箱单与原产地证由供应商或物流上传。",
        "Покупатель загружает подписанный контракт. Инвойс, упаковочный лист и сертификат загружают поставщик и логист.",
        "Buyer uploads the countersigned contract. Invoice, packing list, and certificate are uploaded by supplier or logistics."
    )
    "logistics" -> pickByLang(
        lang,
        "物流商负责上传随货装箱单；合同、发票与原产地证由买卖双方上传。",
        "Логист загружает упаковочный лист. Контракт, инвойс и сертификат загружают стороны сделки.",
        "Logistics uploads the packing list. Contract, invoice, and certificate are uploaded by trade parties."
    )
    else -> pickByLang(
        lang,
        "供应商负责上传出口单证套件（合同、商业发票、装箱单、原产地证书）。",
        "Поставщик загружает экспортный комплект (контракт, инвойс, упаковочный лист, сертификат).",
        "Supplier uploads the export document set (contract, invoice, packing list, certificate of origin)."
    )
}

@Composable
fun DocumentsScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val baseUrl by viewModel.baseUrlFlow.collectAsState()
    val lang by LocaleHelper.currentLang.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val roleCode = session?.roleCode?.lowercase().orEmpty()
    val canUpload = roleCode in UPLOAD_ROLES
    val canScan = roleCode in SCAN_ROLES
    val canVerify = roleCode == "customs"

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Docs, 1=Completeness, 2=Upload
    var listFilter by remember { mutableStateOf("all") } // all, expiring, pending
    var showOrderPicker by remember { mutableStateOf(false) }
    var orderPickerQuery by remember { mutableStateOf("") }

    val activeOrderId = state.selectedDocOrderId ?: state.orders.firstOrNull()?.id ?: 1L
    val activeOrder = state.orders.firstOrNull { it.id == activeOrderId }
    var selectedDocTypeId by remember { mutableStateOf<Long?>(null) }
    var expiresAtInput by remember { mutableStateOf("") }
    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var pickedFileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedMimeType by remember { mutableStateOf("application/octet-stream") }
    var pickedPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Offline preview dialog state (FR-025)
    var previewDoc by remember { mutableStateOf<DocumentDto?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    var previewCachedLocally by remember { mutableStateOf(false) }

    val uploadableDocTypes = remember(state.documentTypes, roleCode) {
        state.documentTypes.filter { canRoleUploadDocType(roleCode, it.code) }
    }

    LaunchedEffect(uploadableDocTypes) {
        if (uploadableDocTypes.isNotEmpty() && uploadableDocTypes.none { it.id == selectedDocTypeId }) {
            selectedDocTypeId = uploadableDocTypes.first().id
        }
    }

    // Camera capture with auto-contrast enhancement (FR-022)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val enhanced = enhanceDocumentContrast(bitmap)
            val baos = ByteArrayOutputStream()
            enhanced.compress(Bitmap.CompressFormat.JPEG, 88, baos)
            val bytes = baos.toByteArray()
            val fname = "scan_${System.currentTimeMillis()}.jpg"
            pickedFileName = fname
            pickedFileBytes = bytes
            pickedMimeType = "image/jpeg"
            pickedPreviewBitmap = enhanced
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        }
    }

    // Local file picker (FR-022)
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val resolvedName = queryDisplayName(context, uri) ?: "document_${System.currentTimeMillis()}"
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val bmp = if (bytes != null && mime.startsWith("image/")) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else null
                withContext(Dispatchers.Main) {
                    if (bytes != null) {
                        pickedFileName = resolvedName
                        pickedFileBytes = bytes
                        pickedMimeType = mime
                        pickedPreviewBitmap = bmp
                    }
                }
            }
        }
    }

    // Expiring count scoped to the currently selected order
    val currentOrderDocs = state.documents.filter { state.orders.isEmpty() || it.order == activeOrderId }
    val expiringCount = currentOrderDocs.count { it.isExpired || it.isExpiringSoon }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardWhite)
                .padding(start = 4.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.fm5_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )
                if (activeOrder != null) {
                    val orderDocCount = currentOrderDocs.size
                    val hasMultipleOrders = state.orders.size > 1
                    val docUnit = pickByLang(lang, "份单证", "док.", "docs")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandBlueSoft,
                            modifier = if (hasMultipleOrders) Modifier.clickable { showOrderPicker = true } else Modifier
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = activeOrder.number,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandBlue
                                )
                                if (hasMultipleOrders) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "· $orderDocCount $docUnit",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
            if (canScan) {
                Button(
                    onClick = { onNavigate(Routes.SCANNER) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.fm5_scan_btn))
                }
            }
        }

        // FR-024: 30-day Expiry Alert Banner (compact single-line)
        if (expiringCount > 0) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = StatusAmberSoft),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                "ru" -> "$expiringCount док. истекают за 30 дн."
                                "en" -> "$expiringCount doc(s) expiring within 30d"
                                else -> "$expiringCount 份单证 30 天内到期"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = {
                            selectedTab = 0
                            listFilter = "expiring"
                        }
                    ) {
                        Text(
                            text = when (lang) {
                                "ru" -> "Показать"
                                "en" -> "View"
                                else -> "查看"
                            },
                            color = StatusAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Searchable Order Picker Dialog (opened from header pill)

        if (showOrderPicker) {
            val q = orderPickerQuery.trim().lowercase()
            val matchedOrders = state.orders.filter { ord ->
                q.isEmpty() ||
                    ord.number.lowercase().contains(q) ||
                    (ord.requestTitle ?: "").lowercase().contains(q) ||
                    (ord.requestTitleTranslated ?: "").lowercase().contains(q) ||
                    (ord.supplierCompanyCn ?: "").lowercase().contains(q) ||
                    (ord.supplierCompanyRu ?: "").lowercase().contains(q) ||
                    (ord.buyerCompanyCn ?: "").lowercase().contains(q) ||
                    (ord.buyerCompanyRu ?: "").lowercase().contains(q)
            }
            AlertDialog(
                onDismissRequest = {
                    showOrderPicker = false
                    orderPickerQuery = ""
                },
                title = {
                    Text(
                        text = pickByLang(lang, "选择要查看单证的订单", "Выберите заказ", "Select Order"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = orderPickerQuery,
                            onValueChange = { orderPickerQuery = it },
                            placeholder = {
                                Text(
                                    text = pickByLang(lang, "搜订单号、品名或企业...", "Поиск заказа...", "Search order, product..."),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (matchedOrders.isEmpty()) {
                                Text(
                                    text = pickByLang(lang, "未找到匹配订单", "Заказы не найдены", "No matching orders"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                matchedOrders.forEach { ord ->
                                    val isSelected = ord.id == activeOrderId
                                    val title = pickTranslatedTitle(lang, ord.requestTitle, ord.requestTitleTranslated, ord.number)
                                    val counterparty = if (roleCode == "supplier") {
                                        pickByLang(lang, ord.buyerCompanyCn, ord.buyerCompanyRu)
                                    } else {
                                        pickByLang(lang, ord.supplierCompanyCn, ord.supplierCompanyRu)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) BrandBlueSoft else PageBg,
                                        border = BorderStroke(1.dp, if (isSelected) BrandBlue else CardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectDocOrder(ord.id)
                                                showOrderPicker = false
                                                orderPickerQuery = ""
                                            }
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(ord.number, fontWeight = FontWeight.Bold, color = BrandBlue, style = MaterialTheme.typography.labelLarge)
                                                PillBadge(localizedStatus(ord.status), BrandBlueSoft, BrandBlue)
                                            }
                                            Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = TextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (counterparty.isNotBlank()) {
                                                Text(counterparty, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showOrderPicker = false
                        orderPickerQuery = ""
                    }) {
                        Text(pickByLang(lang, "关闭", "Закрыть", "Close"))
                    }
                }
            )
        }

        // Role-aware Segmented Tabs (hide Upload tab entirely for read-only roles)
        val safeSelectedTab = if (!canUpload && selectedTab == 2) 0 else selectedTab
        TabRow(
            selectedTabIndex = safeSelectedTab,
            containerColor = CardWhite,
            contentColor = BrandBlue
        ) {
            Tab(
                selected = safeSelectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(stringResource(R.string.fm5_tab_docs), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
            Tab(
                selected = safeSelectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(stringResource(R.string.fm5_tab_completeness), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
            if (canUpload) {
                Tab(
                    selected = safeSelectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.fm5_tab_upload), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        // Feedback Banners
        state.bannerMessage?.let { msg ->
            val compactMsg = msg.replace(Regex("\\S{24,}")) { m ->
                val v = m.value
                v.take(10) + "…" + v.takeLast(6)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BrandBlueSoft)
                    .clickable { viewModel.clearBanner() }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = compactMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandBlue,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "✕",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }
        state.errorMessage?.let { err ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StatusRedSoft)
                    .clickable { viewModel.clearBanner() }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRed,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "✕",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusRed,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }

        // Tab Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "all" to stringResource(R.string.fm5_filter_all),
                            "expiring" to stringResource(R.string.fm5_filter_expiring),
                            "pending" to stringResource(R.string.fm5_filter_pending)
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = listFilter == key,
                                onClick = { listFilter = key },
                                label = { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBlueSoft,
                                    selectedLabelColor = BrandBlue
                                )
                            )
                        }
                    }

                    val filteredDocs = state.documents.filter { doc ->
                        val matchesOrder = state.orders.isEmpty() || doc.order == activeOrderId
                        val matchesFilter = when (listFilter) {
                            "expiring" -> doc.isExpired || doc.isExpiringSoon
                            "pending" -> doc.status == "uploaded"
                            else -> true
                        }
                        matchesOrder && matchesFilter
                    }

                    if (filteredDocs.isEmpty()) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.fm5_empty_docs),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        filteredDocs.forEach { doc ->
                            val isCached = getCachedDocFile(context, doc.id).exists()
                            val docTitle = resolveDocTypeName(lang, doc.typeNameCn, doc.typeNameRu, doc.typeCode)
                            val (statusText, statusBg, statusFg) = when (doc.status) {
                                "verified" -> Triple(stringResource(R.string.fm5_status_verified), StatusGreenSoft, StatusGreen)
                                "rejected" -> Triple(stringResource(R.string.fm5_status_rejected), StatusRedSoft, StatusRed)
                                else -> Triple(stringResource(R.string.fm5_status_uploaded), StatusAmberSoft, StatusAmber)
                            }

                            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                tint = BrandBlue,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = docTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        PillBadge(text = statusText, bg = statusBg, fg = statusFg)
                                    }

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (doc.isExpired) {
                                            PillBadge(
                                                text = stringResource(R.string.fm5_expired_tag),
                                                bg = StatusRedSoft,
                                                fg = StatusRed
                                            )
                                        } else if (doc.isExpiringSoon && doc.daysUntilExpiry != null) {
                                            PillBadge(
                                                text = stringResource(R.string.fm5_expiring_days, doc.daysUntilExpiry),
                                                bg = StatusAmberSoft,
                                                fg = StatusAmber
                                            )
                                        }
                                        if (isCached) {
                                            PillBadge(
                                                text = stringResource(R.string.fm5_cached_tag),
                                                bg = BrandBlueSoft,
                                                fg = BrandBlue
                                            )
                                        }
                                        val expiryPart = if (!doc.expiresAt.isNullOrBlank()) {
                                            when (lang) {
                                                "ru" -> " · Годен до ${doc.expiresAt}"
                                                "en" -> " · Valid until ${doc.expiresAt}"
                                                else -> " · 有效期至 ${doc.expiresAt}"
                                            }
                                        } else ""
                                        Text(
                                            text = "${doc.sizeKb} KB$expiryPart",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (doc.isExpired) StatusRed else TextMuted
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                previewDoc = doc
                                                previewBitmap = null
                                                previewLoading = true
                                                scope.launch {
                                                    val (bmp, cached) = loadOrCacheDocImage(
                                                        context = context,
                                                        doc = doc,
                                                        baseUrl = baseUrl,
                                                        token = session?.accessToken
                                                    )
                                                    previewBitmap = bmp
                                                    previewCachedLocally = cached
                                                    previewLoading = false
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.fm5_preview_btn),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (canVerify && doc.status != "verified") {
                                            Button(
                                                onClick = { viewModel.verifyDocument(doc.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(stringResource(R.string.fm5_verify_btn))
                                            }
                                        }
                                        if (canVerify && doc.status != "rejected") {
                                            OutlinedButton(
                                                onClick = { viewModel.rejectDocument(doc.id) },
                                                border = BorderStroke(1.dp, StatusRedBorder),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(stringResource(R.string.fm5_reject_btn), color = StatusRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val comp = state.completeness
                    CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pickByLang(lang, "订单必传单证完整性", "Комплектность документов", "Required Documents"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMain
                                )
                                Text(
                                    text = "${comp?.completionPct ?: 0}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if ((comp?.missingCount ?: 0) == 0) StatusGreen else BrandBlue
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ((comp?.completionPct ?: 0).coerceIn(0, 100)) / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if ((comp?.missingCount ?: 0) == 0) StatusGreen else BrandBlue,
                                trackColor = BrandBlueSoft
                            )
                            Text(
                                text = stringResource(
                                    R.string.fm5_completeness_stats,
                                    comp?.requiredCount ?: 0,
                                    comp?.uploadedCount ?: 0,
                                    comp?.verifiedCount ?: 0,
                                    comp?.missingCount ?: 0
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    (comp?.items ?: emptyList()).forEach { item ->
                        val isMissingReq = item.isRequired && item.status == "missing"
                        val cardBg = if (isMissingReq) StatusRedSoft else CardWhite
                        val cardBorder = if (isMissingReq) StatusRedBorder else CardBorder
                        val title = resolveDocTypeName(lang, item.nameCn, item.nameRu, item.code)
                        val (stLabel, stBg, stFg) = when (item.status) {
                            "verified" -> Triple(stringResource(R.string.fm5_status_verified), StatusGreenSoft, StatusGreen)
                            "uploaded" -> Triple(stringResource(R.string.fm5_status_uploaded), StatusAmberSoft, StatusAmber)
                            "rejected" -> Triple(stringResource(R.string.fm5_status_rejected), StatusRedSoft, StatusRed)
                            else -> Triple(stringResource(R.string.fm5_status_missing), StatusRedSoft, StatusRed)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextMain
                                        )
                                        PillBadge(
                                            text = if (item.isRequired) stringResource(R.string.fm5_required_tag)
                                            else stringResource(R.string.fm5_optional_tag),
                                            bg = if (item.isRequired) BrandBlueSoft else PageBg,
                                            fg = if (item.isRequired) BrandBlue else TextMuted
                                        )
                                    }
                                    PillBadge(text = stLabel, bg = stBg, fg = stFg)
                                }

                                if (item.status == "missing" || item.status == "rejected") {
                                    if (canRoleUploadDocType(roleCode, item.code)) {
                                        Button(
                                            onClick = {
                                                selectedDocTypeId = item.docTypeId
                                                selectedTab = 2
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                        ) {
                                            Text(stringResource(R.string.fm5_upload_missing_btn))
                                        }
                                    } else {
                                        Text(
                                            text = ownerLabelForDocType(item.code, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (!canUpload) {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.fm5_upload_readonly_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusAmber
                                )
                                Text(
                                    text = stringResource(R.string.fm5_upload_readonly_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                    } else {
                        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val orderDocsForUpload = state.documents.filter { state.orders.isEmpty() || it.order == activeOrderId }
                                val statusByTypeId = orderDocsForUpload.associate { it.type to it.status }
                                val selectedTypeStatus = selectedDocTypeId?.let { statusByTypeId[it] }
                                val isSelectedVerified = selectedTypeStatus == "verified"

                                Text(
                                    text = pickByLang(lang, "拍照或选择文件上传", "Фотосъёмка или выбор файла", "Capture or Pick File to Upload"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMain
                                )

                                Text(
                                    text = uploadHintForRole(roleCode, lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )

                                Text(
                                    text = stringResource(R.string.fm5_select_doctype),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextMuted
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    uploadableDocTypes.forEach { dt ->
                                        val isSel = dt.id == selectedDocTypeId
                                        val isVerifiedType = statusByTypeId[dt.id] == "verified"
                                        val baseLabel = resolveDocTypeName(lang, dt.nameCn, dt.nameRu, dt.code)
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { selectedDocTypeId = dt.id },
                                            label = {
                                                Text(
                                                    text = if (isVerifiedType) "$baseLabel ✓" else baseLabel,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (isVerifiedType) StatusGreenSoft else BrandBlueSoft,
                                                selectedLabelColor = if (isVerifiedType) StatusGreen else BrandBlue,
                                                containerColor = if (isVerifiedType) StatusGreenSoft.copy(alpha = 0.5f) else CardWhite,
                                                labelColor = if (isVerifiedType) StatusGreen else TextMain
                                            )
                                        )
                                    }
                                }

                                if (isSelectedVerified) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = StatusAmberSoft,
                                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = pickByLang(
                                                lang,
                                                "该类型单证已核验归档，无法重复上传。如需上传其他单证，请在上方切换类型。",
                                                "Этот тип документа уже проверен и закреплён. Выберите другой тип выше.",
                                                "This document type is already verified and locked. Select another type above."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusAmber,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else if (selectedTypeStatus == "uploaded" || selectedTypeStatus == "rejected") {
                                    Text(
                                        text = pickByLang(
                                            lang,
                                            "提示：该类型已有未核验记录，重新上传将自动覆盖旧文件。",
                                            "Подсказка: повторная загрузка заменит текущую непроверенную версию.",
                                            "Note: Uploading again will replace the current unverified file."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandBlue
                                    )
                                }

                                val expiryTrimmed = expiresAtInput.trim()
                                val normalizedExpiry: String? = when {
                                    expiryTrimmed.isEmpty() -> null
                                    Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(expiryTrimmed) -> expiryTrimmed
                                    Regex("^\\d{2}\\.\\d{2}\\.\\d{4}$").matches(expiryTrimmed) -> {
                                        val p = expiryTrimmed.split(".")
                                        "${p[2]}-${p[1]}-${p[0]}"
                                    }
                                    else -> ""
                                }
                                val expiryInvalid = expiryTrimmed.isNotEmpty() && normalizedExpiry.isNullOrEmpty()
                                OutlinedTextField(
                                    value = expiresAtInput,
                                    onValueChange = { expiresAtInput = it },
                                    label = {
                                        Text(
                                            pickByLang(
                                                lang,
                                                "证书到期日期（选填，年-月-日）",
                                                "Срок действия (необяз., ДД.ММ.ГГГГ)",
                                                "Expiry Date (optional, YYYY-MM-DD)"
                                            )
                                        )
                                    },
                                    placeholder = {
                                        Text(pickByLang(lang, "2027-01-15", "15.01.2027", "2027-01-15"))
                                    },
                                    isError = expiryInvalid,
                                    supportingText = if (expiryInvalid) {
                                        {
                                            Text(
                                                pickByLang(
                                                    lang,
                                                    "请按 年-月-日 格式填写（如 2027-01-15）",
                                                    "Формат ДД.ММ.ГГГГ (напр. 15.01.2027)",
                                                    "Use YYYY-MM-DD (e.g. 2027-01-15)"
                                                ),
                                                color = StatusRed
                                            )
                                        }
                                    } else null,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                                cameraLauncher.launch(null)
                                            } else {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, BrandBlueBorder)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = BrandBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = pickByLang(lang, "拍照扫描", "Фотоскан", "Scan Photo"),
                                            color = BrandBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { filePickerLauncher.launch("*/*") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.UploadFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.fm5_file_btn),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (pickedFileName != null && pickedFileBytes != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = StatusGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.fm5_file_selected,
                                                pickedFileName!!,
                                                (pickedFileBytes!!.size / 1024).coerceAtLeast(1)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusGreen,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    pickedPreviewBitmap?.let { bmp ->
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                } else {
                                    Text(
                                        text = pickByLang(
                                            lang,
                                            "请先「拍照扫描」或「选择本地文件」后再上传",
                                            "Сначала сделайте фотоскан или выберите файл для загрузки",
                                            "Please scan a photo or pick a file before uploading"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusAmber
                                    )
                                }

                                val hasPickedFile = pickedFileBytes?.isNotEmpty() == true
                                PrimaryBottomButton(
                                    text = stringResource(R.string.fm5_submit_upload),
                                    enabled = !state.isLoading && (selectedDocTypeId != null) && hasPickedFile && !expiryInvalid && !isSelectedVerified,
                                    onClick = {
                                        val typeId = selectedDocTypeId ?: return@PrimaryBottomButton
                                        val bytesToUpload = pickedFileBytes?.takeIf { it.isNotEmpty() } ?: return@PrimaryBottomButton
                                        val fname = pickedFileName ?: "doc_${System.currentTimeMillis()}.pdf"
                                        val expiryClean = normalizedExpiry?.ifBlank { null }
                                        viewModel.uploadDocument(
                                            orderId = activeOrderId,
                                            orderNumber = activeOrder?.number ?: "TR-2026-0418",
                                            typeId = typeId,
                                            fileName = fname,
                                            fileBytes = bytesToUpload,
                                            mimeType = pickedMimeType,
                                            expiresAt = expiryClean,
                                            onUploaded = { created ->
                                                saveDocToLocalCache(context, created.id, bytesToUpload)
                                                pickedFileName = null
                                                pickedFileBytes = null
                                                pickedPreviewBitmap = null
                                                expiresAtInput = ""
                                                selectedTab = 0
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // FR-025 Offline Preview Dialog
    previewDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = {
                Text(
                    text = stringResource(R.string.fm5_preview_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = resolveDocTypeName(lang, doc.typeNameCn, doc.typeNameRu, doc.typeCode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )
                    Text(
                        text = "SHA-256: ${doc.fileHash.take(24)}...",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = TextMuted
                    )
                    if (!doc.expiresAt.isNullOrBlank()) {
                        Text(
                            text = "Exp: ${doc.expiresAt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    if (previewLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.fm5_preview_loading), style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 280.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.fm5_preview_no_image),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    if (previewCachedLocally) {
                        PillBadge(
                            text = stringResource(R.string.fm5_cached_tag),
                            bg = StatusGreenSoft,
                            fg = StatusGreen
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewDoc = null }) {
                    Text(stringResource(R.string.fm5_preview_close))
                }
            }
        )
    }
}

private fun resolveDocTypeName(lang: String, nameCn: String?, nameRu: String?, code: String?): String {
    return when (lang) {
        "ru" -> nameRu?.takeIf { it.isNotBlank() } ?: nameCn?.takeIf { it.isNotBlank() } ?: code.orEmpty()
        "en" -> code?.takeIf { it.isNotBlank() } ?: nameCn?.takeIf { it.isNotBlank() } ?: nameRu.orEmpty()
        else -> nameCn?.takeIf { it.isNotBlank() } ?: nameRu?.takeIf { it.isNotBlank() } ?: code.orEmpty()
    }
}

private fun enhanceDocumentContrast(src: Bitmap): Bitmap {
    val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint()
    val contrast = 1.35f
    val translate = (-0.5f * contrast + 0.5f) * 255f + 12f
    val cm = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    paint.colorFilter = ColorMatrixColorFilter(cm)
    canvas.drawBitmap(src, 0f, 0f, paint)
    return result
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}

private fun getCachedDocFile(context: Context, docId: Long): File {
    val dir = File(context.filesDir, "doc_cache").apply { mkdirs() }
    return File(dir, "doc_$docId.bin")
}

private fun saveDocToLocalCache(context: Context, docId: Long, bytes: ByteArray) {
    runCatching { getCachedDocFile(context, docId).writeBytes(bytes) }
}

private suspend fun loadOrCacheDocImage(
    context: Context,
    doc: DocumentDto,
    baseUrl: String,
    token: String?
): Pair<Bitmap?, Boolean> = withContext(Dispatchers.IO) {
    val cacheFile = getCachedDocFile(context, doc.id)
    if (cacheFile.exists() && cacheFile.length() > 0) {
        val bytes = cacheFile.readBytes()
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        return@withContext Pair(bmp, true)
    }
    val rawUrl = doc.downloadUrl.ifBlank { doc.fileUrl }
    if (rawUrl.isBlank()) return@withContext Pair(null, false)
    val fullUrl = if (rawUrl.startsWith("http")) rawUrl else baseUrl.trimEnd('/') + "/" + rawUrl.trimStart('/')
    runCatching {
        val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 8000
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
        }
        if (conn.responseCode in 200..299) {
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isNotEmpty()) {
                cacheFile.writeBytes(bytes)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                return@withContext Pair(bmp, true)
            }
        }
        Pair(null, false)
    }.getOrDefault(Pair(null, false))
}

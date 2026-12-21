package com.sinorus.tradelite.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PageBg
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.navigation.Routes
import com.sinorus.tradelite.ui.TradeAppViewModel
import java.util.concurrent.Executors

private val ALLOWED_SCAN_ROLES = setOf("supplier", "logistics", "customs")

@Composable
fun ScannerScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onBound: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val lang by LocaleHelper.currentLang.collectAsState()
    val context = LocalContext.current

    val roleCode = session?.roleCode?.lowercase().orEmpty()
    val canScan = roleCode in ALLOWED_SCAN_ROLES

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var manualCode by remember { mutableStateOf("") }
    var lastScannedCode by remember { mutableStateOf("") }
    var lastScanTimestamp by remember { mutableLongStateOf(0L) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardWhite)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.fm5_back_btn),
                        tint = TextMain
                    )
                }
                Text(
                    text = stringResource(R.string.fm5_scanner_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canScan && hasCameraPermission) {
                IconButton(
                    onClick = {
                        torchEnabled = !torchEnabled
                        boundCamera?.cameraControl?.enableTorch(torchEnabled)
                    }
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Default.FlashOff else Icons.Default.FlashOn,
                        contentDescription = if (torchEnabled) stringResource(R.string.fm5_scanner_torch_on)
                        else stringResource(R.string.fm5_scanner_torch_off),
                        tint = BrandBlue
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!canScan) {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.fm5_scanner_denied_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = StatusRed
                        )
                        Text(
                            text = stringResource(R.string.fm5_scanner_denied_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                        OutlinedButton(onClick = onBack, shape = RoundedCornerShape(10.dp)) {
                            Text(stringResource(R.string.fm5_back_btn))
                        }
                    }
                }
                return@Column
            }

            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    CameraBarcodePreview(
                        onCameraReady = { boundCamera = it },
                        onBarcodeDetected = { rawValue ->
                            val now = System.currentTimeMillis()
                            if (rawValue.isNotBlank() && (rawValue != lastScannedCode || now - lastScanTimestamp > 15_000L)) {
                                lastScannedCode = rawValue
                                lastScanTimestamp = now
                                manualCode = rawValue
                                viewModel.resolveBarcode(rawValue, state.selectedDocOrderId)
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 220.dp, height = 140.dp)
                            .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    )
                    Text(
                        text = stringResource(R.string.fm5_scanner_camera_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = stringResource(R.string.fm5_scanner_camera_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Text(stringResource(R.string.fm5_scanner_perm_btn))
                        }
                    }
                }
            }

            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it },
                        label = { Text(stringResource(R.string.fm5_scanner_manual_label)) },
                        placeholder = { Text("TR-2026-0402 / PL-2026-0917 / DOC:1") },
                        singleLine = true,
                        trailingIcon = {
                            if (manualCode.isNotEmpty()) {
                                IconButton(onClick = { manualCode = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = when (lang) {
                            "zh" -> "快捷演示码（点击自动识别）"
                            "ru" -> "Быстрые тестовые коды (нажмите для проверки)"
                            else -> "Quick demo codes (tap to resolve)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val firstOrderNo = state.orders.firstOrNull()?.number ?: "TR-2026-0402"
                        val firstShipment = state.shipments.firstOrNull()
                        val firstShipmentNo = firstShipment?.number ?: "PL-2026-0917"
                        val firstTrackingNo = firstShipment?.trackingNo?.takeIf { it.isNotBlank() }
                        val firstDoc = state.documents.firstOrNull()
                        val firstDocCode = firstDoc?.let { "DOC:${it.id}" } ?: "DOC:1"
                        val firstDocName = when (lang) {
                            "zh" -> firstDoc?.typeNameCn?.takeIf { it.isNotBlank() } ?: firstDocCode
                            "ru" -> firstDoc?.typeNameRu?.takeIf { it.isNotBlank() } ?: firstDocCode
                            else -> firstDoc?.typeCode?.takeIf { it.isNotBlank() } ?: firstDocCode
                        }
                        val quickCodes = buildList {
                            add(firstOrderNo to (if (lang == "zh") "订单 $firstOrderNo" else if (lang == "ru") "Заказ $firstOrderNo" else "Order $firstOrderNo"))
                            add(firstShipmentNo to (if (lang == "zh") "运单 $firstShipmentNo" else if (lang == "ru") "Партия $firstShipmentNo" else "Batch $firstShipmentNo"))
                            if (firstTrackingNo != null) {
                                add(firstTrackingNo to (if (lang == "zh") "物流单 $firstTrackingNo" else if (lang == "ru") "Трек $firstTrackingNo" else "Track $firstTrackingNo"))
                            }
                            add(firstDocCode to (if (lang == "zh") "单证 · $firstDocName" else if (lang == "ru") "Док. · $firstDocName" else "Doc · $firstDocName"))
                        }
                        quickCodes.forEach { (sample, chipLabel) ->
                            FilterChip(
                                selected = manualCode == sample,
                                onClick = {
                                    manualCode = sample
                                    viewModel.resolveBarcode(sample, state.selectedDocOrderId)
                                },
                                label = { Text(chipLabel, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }

                    PrimaryBottomButton(
                        text = stringResource(R.string.fm5_scanner_resolve_btn),
                        enabled = manualCode.isNotBlank() && !state.isLoading,
                        onClick = {
                            viewModel.resolveBarcode(manualCode.trim(), state.selectedDocOrderId)
                        }
                    )
                }
            }

            state.lastScanResult?.let { res ->
                val localizedTitle = when (lang) {
                    "ru" -> res.titleRu.ifBlank { res.titleZh }
                    "en" -> res.titleEn.ifBlank { res.titleZh }
                    else -> res.titleZh.ifBlank { res.titleRu }
                }
                val localizedMatchType = when (res.matchedType.lowercase()) {
                    "order" -> if (lang == "zh") "订单" else if (lang == "ru") "Заказ" else "Order"
                    "shipment", "tracking" -> if (lang == "zh") "运单批次" else if (lang == "ru") "Партия" else "Shipment"
                    "document" -> if (lang == "zh") "单证" else if (lang == "ru") "Документ" else "Document"
                    "batch_bound" -> if (lang == "zh") "批次已绑定" else if (lang == "ru") "Партия привязана" else "Batch Bound"
                    "order_bound" -> if (lang == "zh") "已关联订单" else if (lang == "ru") "Привязано к заказу" else "Order Bound"
                    else -> res.matchedType.uppercase()
                }
                val codePrefix = if (lang == "zh") "编码：" else if (lang == "ru") "Код: " else "Code: "
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.fm5_scanner_result_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusGreen
                            )
                            Spacer(Modifier.weight(1f))
                            PillBadge(
                                text = localizedMatchType,
                                bg = BrandBlueSoft,
                                fg = BrandBlue
                            )
                        }
                        Text(
                            text = localizedTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain
                        )
                        Text(
                            text = "$codePrefix${res.code}" + if (res.orderNumber.isNotBlank()) " · ${res.orderNumber}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted
                        )
                        Button(
                            onClick = {
                                val route = when {
                                    res.targetRoute == "order_detail" -> Routes.ORDER_DETAIL
                                    res.targetRoute == "tracking" || res.matchedType.equals("batch_bound", ignoreCase = true) -> Routes.TRACKING
                                    else -> Routes.DOCUMENTS
                                }
                                onNavigate(route)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Text(stringResource(R.string.fm5_scanner_open_target))
                        }
                    }
                }
            }

            state.errorMessage?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StatusRedSoft, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(text = pickBilingualMessage(lang, err), style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    onCameraReady: (Camera) -> Unit,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage != null) {
                                    val inputImage = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )
                                    barcodeScanner.process(inputImage)
                                        .addOnSuccessListener { barcodes ->
                                            val value = barcodes.firstOrNull()?.rawValue
                                            if (!value.isNullOrBlank()) {
                                                onBarcodeDetected(value)
                                            }
                                        }
                                        .addOnCompleteListener {
                                            imageProxy.close()
                                        }
                                } else {
                                    imageProxy.close()
                                }
                            }
                        }
                    cameraProvider.unbindAll()
                    val cam = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraReady(cam)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

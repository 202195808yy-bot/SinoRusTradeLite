package com.sinorus.tradelite.ui.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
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
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel
import java.security.MessageDigest

private fun computeSignedDigest(baseSha256: String, strokeSummary: String): String {
    if (baseSha256.isBlank() || strokeSummary.isBlank()) return baseSha256
    val bytes = MessageDigest.getInstance("SHA-256")
        .digest("$baseSha256|$strokeSummary".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

@Composable
fun OrderCreateScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onSubmitted: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val offer = state.selectedOffer ?: state.offers.firstOrNull()
    val baseSha256 = state.pendingSignatureSha256 ?: ""
    var agreed by remember { mutableStateOf(true) }
    var showFullHash by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<SnapshotStateList<Offset>>() }
    val totalPoints = strokes.sumOf { it.size }
    val hasSignature = totalPoints >= 5

    val strokeSummary = if (hasSignature) {
        val firstPt = strokes.first().first()
        val lastPt = strokes.last().last()
        "strokes=${strokes.size};pts=$totalPoints;s=${firstPt.x.toInt()},${firstPt.y.toInt()};e=${lastPt.x.toInt()},${lastPt.y.toInt()}"
    } else ""
    val effectiveSha256 = remember(baseSha256, strokeSummary) {
        computeSignedDigest(baseSha256, strokeSummary)
    }

    val supplierLabel = offer?.let {
        pickByLang(currentLang, it.supplierCompanyCn, it.supplierCompanyRu, "#${it.supplierCompany}")
    } ?: "—"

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
                Text(stringResource(R.string.order_create_title), color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(supplierLabel, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            PillBadge(
                pickByLang(currentLang, "电子签约", "Подпись", "E-Sign"),
                BrandBlueSoft,
                BrandBlue
            )
        }

        state.errorMessage?.let { err ->
            Surface(shape = RoundedCornerShape(10.dp), color = StatusRedSoft, modifier = Modifier.fillMaxWidth()) {
                Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_supplier_label, supplierLabel), fontWeight = FontWeight.Bold, color = TextMain, modifier = Modifier.weight(1f))
                    PillBadge(stringResource(R.string.order_pep_badge), BrandBlueSoft, BrandBlue)
                }
                if (offer != null) {
                    Text("${offer.incoterms} · MOQ ${offer.moq} · ${stringResource(R.string.lead_days_short, offer.leadDays)} · ${offer.validUntil}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_total_label), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        text = offer?.let { "${it.price} ${it.currency}" } ?: "—",
                        color = BrandBlue,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Handwritten Signature Pad + SHA-256 E-Signature binding (63-FZ PEP)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pickByLang(currentLang, "手写签字确认", "Рукописная подпись", "Handwritten Signature"),
                        fontWeight = FontWeight.Bold,
                        color = TextMain
                    )
                    if (strokes.isNotEmpty()) {
                        TextButton(onClick = { strokes.clear() }) {
                            Text(
                                pickByLang(currentLang, "清除重写", "Очистить", "Clear"),
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusRed
                            )
                        }
                    } else {
                        PillBadge(
                            pickByLang(currentLang, "必填", "Обязательно", "Required"),
                            StatusAmberSoft,
                            StatusAmber
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.5.dp, if (hasSignature) StatusGreen else CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        val currentStroke = mutableStateListOf(down.position)
                                        strokes.add(currentStroke)
                                        do {
                                            val event = awaitPointerEvent()
                                            event.changes.forEach { change ->
                                                if (change.pressed) {
                                                    currentStroke.add(change.position)
                                                    change.consume()
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                        ) {
                            // Subtle baseline guide for signing
                            val baselineY = size.height * 0.78f
                            drawLine(
                                color = Color(0xFFE2E8F0),
                                start = Offset(24f, baselineY),
                                end = Offset(size.width - 24f, baselineY),
                                strokeWidth = 2f
                            )
                            val inkColor = Color(0xFF0F172A)
                            val strokeStyle = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            strokes.forEach { pts ->
                                if (pts.size == 1) {
                                    drawCircle(color = inkColor, radius = 2.dp.toPx(), center = pts.first())
                                } else if (pts.size > 1) {
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        for (i in 1 until pts.size) {
                                            lineTo(pts[i].x, pts[i].y)
                                        }
                                    }
                                    drawPath(path = path, color = inkColor, style = strokeStyle)
                                }
                            }
                        }

                        if (strokes.isEmpty()) {
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "请在此区域内手写签名",
                                    "Поставьте подпись пальцем в этой области",
                                    "Sign here with your finger"
                                ),
                                color = TextMuted.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                HorizontalDivider(color = CardBorder)

                val shortDigest = if (effectiveSha256.length > 12) {
                    "${effectiveSha256.take(6)}…${effectiveSha256.takeLast(4)}"
                } else effectiveSha256.ifBlank { "—" }
                Surface(
                    onClick = { showFullHash = !showFullHash },
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasSignature) StatusGreenSoft else BrandBlueSoft.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (hasSignature) {
                                    pickByLang(currentLang, "✓ 63-ФЗ 电子签章已绑定 · $shortDigest", "✓ 63-ФЗ ПЭП · $shortDigest", "✓ 63-FZ E-Sign · $shortDigest")
                                } else {
                                    pickByLang(currentLang, "63-ФЗ 电子签章 · 待手写签名", "63-ФЗ ПЭП · Ожидает подписи", "63-FZ E-Sign · Awaiting signature")
                                },
                                color = if (hasSignature) StatusGreen else TextMuted,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (showFullHash) "▴" else "▾",
                                color = if (hasSignature) StatusGreen else TextMuted,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (showFullHash) {
                            Text(
                                text = "SHA-256: ${effectiveSha256.ifBlank { "—" }}",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMain
                            )
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = BrandBlueSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                        Text(stringResource(R.string.order_terms_agree), style = MaterialTheme.typography.bodySmall, color = TextMain, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (!hasSignature) {
            Text(
                text = pickByLang(
                    currentLang,
                    "请先在上方签字区完成手写签名，再提交确认订单。",
                    "Сначала поставьте подпись выше, чтобы подтвердить заказ.",
                    "Please draw your signature above before confirming the order."
                ),
                color = StatusAmber,
                style = MaterialTheme.typography.labelMedium
            )
        }

        PrimaryBottomButton(
            text = stringResource(R.string.order_submit_btn),
            enabled = agreed && hasSignature && offer != null && !state.isLoading,
            onClick = {
                if (offer != null && hasSignature) {
                    viewModel.confirmOffer(offer.id, effectiveSha256, onOrderCreated = onSubmitted)
                }
            }
        )
        Spacer(Modifier.height(12.dp))
    }
}

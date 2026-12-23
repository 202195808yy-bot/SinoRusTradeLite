package com.sinorus.tradelite.ui.finance

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.network.PaymentDto
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun formatAmountWithCommas(raw: String): String {
    val num = raw.toDoubleOrNull() ?: return raw
    return String.format(java.util.Locale.US, "%,.2f", num)
}

@Composable
fun PaymentsScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onOpenOrderDocs: (Long) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val roleCode = session?.roleCode ?: ""
    val userCompanyId = session?.companyId
    val activeOrgName = remember(state.organizations, session, currentLang) {
        val activeOrg = state.organizations.firstOrNull { it.isActive }
        if (activeOrg != null) {
            pickByLang(currentLang, activeOrg.nameCn.ifBlank { activeOrg.nameRu }, activeOrg.nameRu, activeOrg.nameRu)
        } else {
            session?.companyName.orEmpty()
        }
    }
    var bankRef by remember { mutableStateOf("CIPS-20261216-90421") }

    // Confirmation dialogs & optional bank receipt upload state
    var pendingSubmitPayment by remember { mutableStateOf<PaymentDto?>(null) }
    var pendingConfirmPayment by remember { mutableStateOf<PaymentDto?>(null) }
    var pendingDisputePayment by remember { mutableStateOf<PaymentDto?>(null) }
    var dialogBankRef by remember { mutableStateOf("") }
    var receiptFileName by remember { mutableStateOf<String?>(null) }
    var receiptBytes by remember { mutableStateOf<ByteArray?>(null) }
    var receiptMime by remember { mutableStateOf("application/octet-stream") }
    var receiptPreview by remember { mutableStateOf<Bitmap?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                var resolvedName = "bank_receipt_${System.currentTimeMillis()}.jpg"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) {
                        cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { resolvedName = it }
                    }
                }
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val bmp = if (bytes != null && mime.startsWith("image/")) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else null
                withContext(Dispatchers.Main) {
                    if (bytes != null) {
                        receiptFileName = resolvedName
                        receiptBytes = bytes
                        receiptMime = mime
                        receiptPreview = bmp
                    }
                }
            }
        }
    }

    val filterOrderId = state.selectedPaymentOrderId
    val filterOrderNumber = filterOrderId?.let { oid ->
        state.orders.firstOrNull { it.id == oid }?.number
            ?: state.payments.firstOrNull { it.order == oid }?.orderNumber
            ?: "#$oid"
    }
    val displayedPayments = if (filterOrderId != null) {
        state.payments.filter { it.order == filterOrderId }
    } else {
        state.payments
    }
    val primaryStatus = displayedPayments.firstOrNull()?.status?.lowercase()
    val activeStep = when (primaryStatus) {
        "confirmed" -> 3
        "submitted", "partial" -> 2
        else -> 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with back navigation and active company context
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = pickByLang(currentLang, "返回", "Назад", "Back"),
                        tint = TextMain
                    )
                }
                Column(modifier = Modifier.padding(start = 4.dp)) {
                    Text(
                        pickByLang(currentLang, "结算与对账", "Расчёты и сверка", "Settlement & Billing"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextMain
                    )
                    if (activeOrgName.isNotBlank()) {
                        Text(
                            text = activeOrgName,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Compact 3-step visual settlement progress bar
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val steps = listOf(
                    1 to pickByLang(currentLang, "① 买方打款", "① Оплата", "1. Buyer Pay"),
                    2 to pickByLang(currentLang, "② 卖方查账", "② Проверка", "2. Verify"),
                    3 to pickByLang(currentLang, "③ 核销结清", "③ Закрыто", "3. Settled")
                )
                steps.forEach { (idx, label) ->
                    val isDone = activeStep > idx || (activeStep == 3 && idx == 3)
                    val isCurrent = activeStep == idx && activeStep < 3
                    val bg = when {
                        isDone -> StatusGreenSoft
                        isCurrent -> BrandBlueSoft
                        else -> Color(0xFFF3F4F6)
                    }
                    val fg = when {
                        isDone -> StatusGreen
                        isCurrent -> BrandBlue
                        else -> TextMuted
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent || isDone) FontWeight.SemiBold else FontWeight.Normal,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        state.bannerMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    color = StatusGreen,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
        state.errorMessage?.let { err ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusAmberSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    color = StatusAmber,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        if (filterOrderId != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusAmberSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pickByLang(
                            currentLang,
                            "当前筛选订单：$filterOrderNumber",
                            "Фильтр по заказу: $filterOrderNumber",
                            "Filtered Order: $filterOrderNumber"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusAmber
                    )
                    Surface(
                        onClick = { viewModel.selectPaymentOrder(null) },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White
                    ) {
                        Text(
                            text = pickByLang(currentLang, "查看全部账单", "Все счета", "Show All"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (displayedPayments.isEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = pickByLang(
                            currentLang,
                            if (filterOrderId != null) "当前订单（$filterOrderNumber）暂无待核销账单" else "暂无结算账单记录",
                            if (filterOrderId != null) "По заказу $filterOrderNumber пока нет счетов" else "Нет записей об оплатах",
                            if (filterOrderId != null) "No invoices yet for order $filterOrderNumber" else "No payment invoices yet"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )
                    if (filterOrderId != null) {
                        OutlinedButton(onClick = { viewModel.selectPaymentOrder(null) }) {
                            Text(pickByLang(currentLang, "查看全部订单账单", "Показать все счета", "View All Invoices"))
                        }
                    }
                }
            }
        }

        displayedPayments.forEach { pay ->
            val st = pay.status.lowercase()
            val isPending = st == "pending"
            val isSubmitted = st == "submitted" || st == "partial"
            val isConfirmed = st == "confirmed"
            val isDisputed = st == "disputed"

            val isBuyerSide = userCompanyId != null && pay.buyerCompanyId == userCompanyId
            val isSupplierSide = userCompanyId != null && pay.supplierCompanyId == userCompanyId
            val buyerName = pickByLang(currentLang, pay.buyerCompanyCn.orEmpty(), pay.buyerCompanyRu.orEmpty(), pay.buyerCompanyRu.orEmpty())
            val supplierName = pickByLang(currentLang, pay.supplierCompanyCn.orEmpty(), pay.supplierCompanyRu.orEmpty(), pay.supplierCompanyRu.orEmpty())

            val (badgeText, badgeBg, badgeFg) = when (st) {
                "confirmed" -> Triple(
                    pickByLang(currentLang, "已确认收款", "Оплата подтверждена", "Confirmed"),
                    StatusGreenSoft,
                    StatusGreen
                )
                "submitted" -> Triple(
                    pickByLang(currentLang, "买方已付款 · 待核销", "Оплачено · ждёт проверки", "Paid · Awaiting Receipt"),
                    BrandBlueSoft,
                    BrandBlue
                )
                "partial" -> Triple(
                    pickByLang(currentLang, "部分付款", "Частично оплачено", "Partial"),
                    BrandBlueSoft,
                    BrandBlue
                )
                "disputed" -> Triple(
                    pickByLang(currentLang, "未到账 · 争议中", "Спор по оплате", "Disputed"),
                    StatusAmberSoft,
                    StatusAmber
                )
                else -> Triple(
                    pickByLang(currentLang, "待买方付款", "Ожидает оплаты", "Awaiting Payment"),
                    StatusAmberSoft,
                    StatusAmber
                )
            }

            val methodLabel = when (pay.method.lowercase()) {
                "bank_transfer", "wire", "swift" -> pickByLang(currentLang, "银行电汇", "Банковский перевод", "Bank Transfer")
                "letter_of_credit", "lc", "l/c" -> pickByLang(currentLang, "信用证", "Аккредитив", "L/C")
                else -> pay.method
            }

            val canSubmit = pay.canSubmitPayment || (
                (isPending || isDisputed) &&
                    (roleCode == "admin" || (roleCode in setOf("buyer", "finance") && isBuyerSide))
                )
            val canConfirm = pay.canConfirmReceipt || (
                !isConfirmed &&
                    (roleCode == "admin" || (roleCode == "finance" && isSupplierSide && isSubmitted))
                )
            val canDispute = isSubmitted &&
                (roleCode == "admin" || (roleCode == "finance" && isSupplierSide))

            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pay.number, fontWeight = FontWeight.Bold, color = TextMain)
                        PillBadge(text = badgeText, bg = badgeBg, fg = badgeFg)
                    }

                    val receiptDoc = state.documents.firstOrNull {
                        it.order == pay.order && (
                            it.fileUrl.contains("bank_receipt_${pay.number}", ignoreCase = true) ||
                                it.fileUrl.contains("bank_receipt_", ignoreCase = true)
                            )
                    }
                    val receiptDisplayName = receiptDoc?.fileUrl?.substringAfterLast('/')?.ifBlank { receiptDoc.fileUrl }
                    Text(
                        "${formatAmountWithCommas(pay.amount)} ${pay.currency}",
                        color = BrandBlue,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.home_order_method, pay.orderNumber ?: "#${pay.order}", methodLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    if (buyerName.isNotBlank() || supplierName.isNotBlank()) {
                        Text(
                            text = pickByLang(
                                currentLang,
                                "付款方：$buyerName  →  收款方：$supplierName",
                                "Плательщик: $buyerName → Получатель: $supplierName",
                                "Payer: $buyerName → Payee: $supplierName"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    // Visual counterparty payment proof card so BOTH sides clearly see if payment was made
                    when {
                        isSubmitted -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrandBlueSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = pickByLang(
                                            currentLang,
                                            if (isBuyerSide) "✓ 您已提交付款凭证，正等待卖方财务查账核销" else "✓ 买方已付款！请查账核对下方流水号后点击核销",
                                            if (isBuyerSide) "✓ Платёжное поручение отправлено, ждёт подтверждения поставщика" else "✓ Покупатель оплатил! Проверьте банковский референс ниже",
                                            if (isBuyerSide) "✓ Payment proof submitted; awaiting supplier confirmation" else "✓ Buyer has paid! Verify bank ref below and confirm"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandBlue
                                    )
                                    if (!pay.bankRef.isNullOrBlank()) {
                                        Text(
                                            text = pickByLang(currentLang, "银行流水号：${pay.bankRef}", "Референс: ${pay.bankRef}", "Bank Ref: ${pay.bankRef}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMain
                                        )
                                    }
                                    if (!pay.paidAt.isNullOrBlank()) {
                                        Text(
                                            text = pickByLang(currentLang, "付款时间：${pay.paidAt.take(19).replace('T', ' ')}", "Время оплаты: ${pay.paidAt.take(19).replace('T', ' ')}", "Paid at: ${pay.paidAt.take(19).replace('T', ' ')}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    if (receiptDoc != null && !receiptDisplayName.isNullOrBlank()) {
                                        Surface(
                                            onClick = { onOpenOrderDocs(pay.order) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White
                                        ) {
                                            Text(
                                                text = pickByLang(
                                                    currentLang,
                                                    "📎 已附银行水单：$receiptDisplayName（点击查看 →）",
                                                    "📎 Квитанция: $receiptDisplayName (открыть →)",
                                                    "📎 Receipt: $receiptDisplayName (View →)"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandBlue,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        isConfirmed -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = pickByLang(
                                            currentLang,
                                            "✓ 卖方财务已确认资金到账并完成核销",
                                            "✓ Поступление средств подтверждено финансистом",
                                            "✓ Funds received and reconciled by Supplier Finance"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StatusGreen
                                    )
                                    if (!pay.bankRef.isNullOrBlank()) {
                                        Text(
                                            text = pickByLang(currentLang, "银行流水号：${pay.bankRef}", "Референс: ${pay.bankRef}", "Bank Ref: ${pay.bankRef}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMain
                                        )
                                    }
                                    if (!pay.confirmedByName.isNullOrBlank()) {
                                        Text(
                                            text = pickByLang(currentLang, "核销人：${pay.confirmedByName}", "Подтвердил: ${pay.confirmedByName}", "Confirmed by: ${pay.confirmedByName}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                        isDisputed -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusAmberSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "⚠ 卖方财务标记暂未查到该笔到账（流水号：${pay.bankRef ?: "-"}），请买方核对后重新提交凭证。",
                                        "⚠ Поставщик не подтвердил поступление (${pay.bankRef ?: "-"}). Покупателю необходимо перепроверить референс.",
                                        "⚠ Supplier flagged funds not received (${pay.bankRef ?: "-"}). Buyer should verify and re-submit."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusAmber,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        isPending && isSupplierSide -> {
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "等待买方打款并提交 SWIFT/CIPS 付款流水号，对方付款后此处将高亮显示凭证。",
                                    "Ожидание оплаты от покупателя. После отправки платёжного поручения здесь появится референс.",
                                    "Waiting for buyer payment. Bank reference will appear here once submitted."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    // Role-aware action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canSubmit) {
                            Button(
                                enabled = !state.isLoading,
                                onClick = {
                                    dialogBankRef = pay.bankRef?.takeIf { it.isNotBlank() } ?: bankRef
                                    receiptFileName = null
                                    receiptBytes = null
                                    receiptPreview = null
                                    pendingSubmitPayment = pay
                                }
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Text(
                                        pickByLang(
                                            currentLang,
                                            if (isDisputed) "重新提交付款凭证" else "提交付款凭证 / 标记已付款",
                                            if (isDisputed) "Отправить референс повторно" else "Отправить оплату",
                                            if (isDisputed) "Resubmit Proof" else "Submit Payment Proof"
                                        )
                                    )
                                }
                            }
                        }

                        if (canConfirm) {
                            Button(
                                enabled = !state.isLoading,
                                onClick = { pendingConfirmPayment = pay }
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Text(
                                        pickByLang(
                                            currentLang,
                                            "确认到账核销",
                                            "Подтвердить поступление",
                                            "Confirm Receipt"
                                        )
                                    )
                                }
                            }
                        }

                        if (canDispute) {
                            OutlinedButton(
                                enabled = !state.isLoading,
                                onClick = { pendingDisputePayment = pay }
                            ) {
                                Text(
                                    pickByLang(
                                        currentLang,
                                        "未到账",
                                        "Не поступило",
                                        "Not Received"
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    pendingSubmitPayment?.let { targetPay ->
        val targetBuyer = pickByLang(currentLang, targetPay.buyerCompanyCn.orEmpty(), targetPay.buyerCompanyRu.orEmpty(), targetPay.buyerCompanyRu.orEmpty())
        val targetSupplier = pickByLang(currentLang, targetPay.supplierCompanyCn.orEmpty(), targetPay.supplierCompanyRu.orEmpty(), targetPay.supplierCompanyRu.orEmpty())
        AlertDialog(
            onDismissRequest = { pendingSubmitPayment = null },
            title = {
                Text(
                    pickByLang(
                        currentLang,
                        "核对并提交付款凭证",
                        "Проверка платёжного поручения",
                        "Confirm Payment Proof"
                    ),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrandBlueSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "账单：${targetPay.number}（订单 ${targetPay.orderNumber ?: "#${targetPay.order}"}）",
                                    "Счёт: ${targetPay.number} (Заказ ${targetPay.orderNumber ?: "#${targetPay.order}"})",
                                    "Invoice: ${targetPay.number} (Order ${targetPay.orderNumber ?: "#${targetPay.order}" })"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMain,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "收款方：$targetSupplier",
                                    "Получатель: $targetSupplier",
                                    "Payee: $targetSupplier"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMain
                            )
                            if (targetBuyer.isNotBlank()) {
                                Text(
                                    text = pickByLang(
                                        currentLang,
                                        "付款方：$targetBuyer",
                                        "Плательщик: $targetBuyer",
                                        "Payer: $targetBuyer"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "付款金额：${targetPay.amount} ${targetPay.currency}",
                                    "Сумма оплаты: ${targetPay.amount} ${targetPay.currency}",
                                    "Amount: ${targetPay.amount} ${targetPay.currency}"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue
                            )
                        }
                    }

                    OutlinedTextField(
                        value = dialogBankRef,
                        onValueChange = { dialogBankRef = it },
                        label = {
                            Text(
                                pickByLang(
                                    currentLang,
                                    "银行流水号（可修改）",
                                    "Банковский референс (SWIFT / CIPS)",
                                    "Bank Reference (Editable)"
                                )
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Optional bank transfer receipt screenshot / PDF upload
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = pickByLang(
                                currentLang,
                                "银行水单截图 / PDF（可选，自动归档至订单单证）",
                                "Квитанция / платёжное поручение (опционально)",
                                "Bank Receipt Screenshot / PDF (Optional)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { receiptPicker.launch("*/*") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    pickByLang(
                                        currentLang,
                                        if (receiptFileName == null) "上传银行水单截图" else "更换水单文件",
                                        if (receiptFileName == null) "Прикрепить квитанцию" else "Заменить файл",
                                        if (receiptFileName == null) "Attach Receipt" else "Replace File"
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            if (receiptFileName != null) {
                                TextButton(onClick = {
                                    receiptFileName = null
                                    receiptBytes = null
                                    receiptPreview = null
                                }) {
                                    Text(pickByLang(currentLang, "移除", "Убрать", "Clear"))
                                }
                            }
                        }
                        receiptFileName?.let { fname ->
                            Text(
                                text = "✓ $fname (${(receiptBytes?.size ?: 0) / 1024} KB)",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusGreen
                            )
                        }
                        receiptPreview?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = receiptFileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = dialogBankRef.isNotBlank() && !state.isLoading,
                    onClick = {
                        val cleanRef = dialogBankRef.trim()
                        bankRef = cleanRef
                        viewModel.submitPayment(
                            paymentId = targetPay.id,
                            orderNumber = targetPay.orderNumber ?: "#${targetPay.order}",
                            bankRef = cleanRef,
                            orderId = targetPay.order,
                            receiptFileName = receiptFileName?.let { "bank_receipt_${targetPay.number}_$it" },
                            receiptBytes = receiptBytes,
                            receiptMimeType = receiptMime
                        )
                        pendingSubmitPayment = null
                    }
                ) {
                    Text(pickByLang(currentLang, "确认提交", "Подтвердить", "Confirm Submit"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSubmitPayment = null }) {
                    Text(pickByLang(currentLang, "取消", "Отмена", "Cancel"))
                }
            }
        )
    }

    // Supplier Finance: confirm bank receipt dialog (prevent accidental settlement)
    pendingConfirmPayment?.let { targetPay ->
        val targetSupplier = pickByLang(currentLang, targetPay.supplierCompanyCn.orEmpty(), targetPay.supplierCompanyRu.orEmpty(), targetPay.supplierCompanyRu.orEmpty())
        AlertDialog(
            onDismissRequest = { pendingConfirmPayment = null },
            title = {
                Text(
                    pickByLang(currentLang, "确认资金已到账并核销？", "Подтвердить поступление средств?", "Confirm Bank Receipt?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusGreenSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${targetPay.number} · ${targetPay.orderNumber ?: "#${targetPay.order}"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "入账金额：${formatAmountWithCommas(targetPay.amount)} ${targetPay.currency}",
                                    "Сумма: ${formatAmountWithCommas(targetPay.amount)} ${targetPay.currency}",
                                    "Amount: ${formatAmountWithCommas(targetPay.amount)} ${targetPay.currency}"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusGreen
                            )
                            Text(
                                text = pickByLang(currentLang, "收款企业：$targetSupplier", "Получатель: $targetSupplier", "Payee: $targetSupplier"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMain
                            )
                            if (!targetPay.bankRef.isNullOrBlank()) {
                                Text(
                                    text = pickByLang(currentLang, "核对流水号：${targetPay.bankRef}", "Референс: ${targetPay.bankRef}", "Bank Ref: ${targetPay.bankRef}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMain
                                )
                            }
                        }
                    }
                    Text(
                        text = pickByLang(
                            currentLang,
                            "请确认企业银行账户已实际收到该笔款项。核销后将自动完成订单第 7 阶段（财务结算与归档）并同步通知买方。",
                            "Убедитесь, что средства фактически зачислены на счёт. После подтверждения заказ автоматически перейдёт в статус «Завершён».",
                            "Please verify funds have arrived in your bank account. Confirming will complete Stage 7 and close the order."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !state.isLoading,
                    onClick = {
                        viewModel.confirmPayment(
                            targetPay.id,
                            targetPay.orderNumber ?: "#${targetPay.order}",
                            targetPay.bankRef?.takeIf { it.isNotBlank() } ?: bankRef
                        )
                        pendingConfirmPayment = null
                    }
                ) {
                    Text(pickByLang(currentLang, "确认到账核销", "Подтвердить", "Confirm Receipt"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmPayment = null }) {
                    Text(pickByLang(currentLang, "取消", "Отмена", "Cancel"))
                }
            }
        )
    }

    // Supplier Finance: flag payment as not received / disputed
    pendingDisputePayment?.let { targetPay ->
        AlertDialog(
            onDismissRequest = { pendingDisputePayment = null },
            title = {
                Text(
                    pickByLang(currentLang, "标记为「未到账」？", "Отметить как «Не поступило»?", "Flag as Not Received?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = pickByLang(
                        currentLang,
                        "确认后，账单 ${targetPay.number}（流水号：${targetPay.bankRef ?: "-"}）将标记为「未到账 · 争议中」，系统会提醒买方核对银行水单并重新提交。",
                        "Счёт ${targetPay.number} (референс: ${targetPay.bankRef ?: "-"}) будет переведён в статус «Спор», покупатель получит уведомление.",
                        "Invoice ${targetPay.number} (Ref: ${targetPay.bankRef ?: "-"}) will be marked Disputed and the buyer will be asked to re-verify."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    enabled = !state.isLoading,
                    onClick = {
                        viewModel.disputePayment(targetPay.id)
                        pendingDisputePayment = null
                    }
                ) {
                    Text(pickByLang(currentLang, "确认标记未到账", "Подтвердить", "Flag Not Received"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisputePayment = null }) {
                    Text(pickByLang(currentLang, "取消", "Отмена", "Cancel"))
                }
            }
        )
    }
}

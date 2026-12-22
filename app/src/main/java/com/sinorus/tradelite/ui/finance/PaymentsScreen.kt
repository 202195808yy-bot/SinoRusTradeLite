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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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

@Composable
fun PaymentsScreen(viewModel: TradeAppViewModel) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val roleCode = session?.roleCode ?: ""
    val userCompanyId = session?.companyId
    var bankRef by remember { mutableStateOf("CIPS-20261216-90421") }

    // Confirmation dialog & optional bank receipt upload state
    var pendingSubmitPayment by remember { mutableStateOf<PaymentDto?>(null) }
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

    val anyCanSubmit = state.payments.any { it.canSubmitPayment } || roleCode in setOf("buyer", "finance", "admin")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.payments_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextMain
            )
        }

        // B2B Two-step workflow explainer banner
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = BrandBlueSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = pickByLang(
                    currentLang,
                    "跨境结算流程：① 买方打款后填写 SWIFT/CIPS 流水号并「提交付款凭证」 → ② 卖方收到通知核对流水号 → ③ 卖方财务点击「确认到账核销」完成结清。",
                    "Порядок расчётов: ① Покупатель указывает SWIFT/CIPS и отправляет платёжное поручение → ② Поставщик видит референс оплаты → ③ Финансист поставщика подтверждает поступление.",
                    "Settlement flow: 1) Buyer submits SWIFT/CIPS proof → 2) Supplier views payment proof → 3) Supplier Finance confirms bank receipt."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = BrandBlue,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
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

        if (anyCanSubmit) {
            OutlinedTextField(
                value = bankRef,
                onValueChange = { bankRef = it },
                label = { Text(stringResource(R.string.pay_bank_ref_label)) },
                supportingText = {
                    Text(
                        pickByLang(
                            currentLang,
                            "默认填入示例流水号，可直接修改为实际银行水单编号",
                            "По умолчанию указан пример; замените на реальный референс банка",
                            "Prefilled sample ref — edit to your actual bank transfer reference"
                        ),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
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

                    Text(
                        "${pay.amount} ${pay.currency}",
                        color = BrandBlue,
                        style = MaterialTheme.typography.titleMedium,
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
                                onClick = {
                                    viewModel.confirmPayment(
                                        pay.id,
                                        pay.orderNumber ?: "#${pay.order}",
                                        pay.bankRef?.takeIf { it.isNotBlank() } ?: bankRef
                                    )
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
                                onClick = { viewModel.disputePayment(pay.id) }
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
}

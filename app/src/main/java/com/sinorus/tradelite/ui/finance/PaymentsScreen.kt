package com.sinorus.tradelite.ui.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color

@Composable
fun PaymentsScreen(viewModel: TradeAppViewModel) {
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val roleCode = session?.roleCode ?: ""
    val canConfirmPayment = roleCode in setOf("finance", "admin")
    var bankRef by remember { mutableStateOf("CIPS-20261216-90421") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.payments_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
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

        if (canConfirmPayment) {
            OutlinedTextField(
                value = bankRef,
                onValueChange = { bankRef = it },
                label = { Text(stringResource(R.string.pay_bank_ref_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = pickByLang(
                    currentLang,
                    "当前角色仅可查看本企业订单的付款状态；付款确认由财务专员处理。",
                    "Просмотр статуса оплаты по вашим заказам. Подтверждение выполняет финансовый специалист.",
                    "Read-only payment status for your orders. Confirmation is handled by Finance."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }

        state.payments.forEach { pay ->
            val confirmed = pay.status == "confirmed"
            val methodLabel = when (pay.method.lowercase()) {
                "bank_transfer", "wire", "swift" -> pickByLang(currentLang, "银行电汇", "Банковский перевод", "Bank Transfer")
                "letter_of_credit", "lc", "l/c" -> pickByLang(currentLang, "信用证", "Аккредитив", "L/C")
                else -> pay.method
            }
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(pay.number, fontWeight = FontWeight.Bold, color = TextMain)
                        PillBadge(
                            text = localizedStatus(pay.status),
                            bg = if (confirmed) StatusGreenSoft else StatusAmberSoft,
                            fg = if (confirmed) StatusGreen else StatusAmber
                        )
                    }
                    Text("${pay.amount} ${pay.currency}", color = BrandBlue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.home_order_method, pay.orderNumber ?: "#${pay.order}", methodLabel), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    if (!pay.bankRef.isNullOrBlank()) {
                        Text(stringResource(R.string.pay_ref_prefix, pay.bankRef), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    if (!confirmed && canConfirmPayment) {
                        Button(
                            enabled = !state.isLoading,
                            onClick = { viewModel.confirmPayment(pay.id, pay.orderNumber ?: "#${pay.order}", bankRef) }
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Text(stringResource(R.string.pay_confirm_btn))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

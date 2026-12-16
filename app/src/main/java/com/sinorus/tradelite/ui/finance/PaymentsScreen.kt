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
import com.sinorus.tradelite.core.localizedStatus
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
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun PaymentsScreen(viewModel: TradeAppViewModel) {
    val state by viewModel.uiState.collectAsState()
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
            PillBadge("UC-10", BrandBlueSoft, BrandBlue)
        }

        OutlinedTextField(
            value = bankRef,
            onValueChange = { bankRef = it },
            label = { Text(stringResource(R.string.pay_bank_ref_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        state.payments.forEach { pay ->
            val confirmed = pay.status == "confirmed"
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
                    Text(stringResource(R.string.home_order_method, pay.orderNumber ?: "#${pay.order}", pay.method), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    if (!pay.bankRef.isNullOrBlank()) {
                        Text(stringResource(R.string.pay_ref_prefix, pay.bankRef), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    if (!confirmed) {
                        Button(
                            onClick = { viewModel.confirmPayment(pay.id, pay.orderNumber ?: "#${pay.order}", bankRef) }
                        ) {
                            Text(stringResource(R.string.pay_confirm_btn))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

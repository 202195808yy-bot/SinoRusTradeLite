package com.sinorus.tradelite.ui.docs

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizedStatus
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun DocumentsScreen(viewModel: TradeAppViewModel) {
    val state by viewModel.uiState.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    var fileName by remember { mutableStateOf("cmr_waybill_0418.pdf") }
    val firstOrder = state.orders.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.docs_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
            PillBadge("UC-08", BrandBlueSoft, BrandBlue)
        }

        state.documents.forEach { doc ->
            val verified = doc.status == "verified"
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(pickByLang(currentLang, doc.typeNameCn, doc.typeNameRu, doc.typeCode ?: "DOC"), fontWeight = FontWeight.Bold, color = TextMain, modifier = Modifier.weight(1f))
                        PillBadge(
                            text = localizedStatus(doc.status),
                            bg = if (verified) StatusGreenSoft else StatusAmberSoft,
                            fg = if (verified) StatusGreen else StatusAmber
                        )
                    }
                    Text(
                        "${doc.orderNumber ?: "#${doc.order}"} · " + stringResource(R.string.home_expires_kb, doc.expiresAt ?: "—", doc.sizeKb),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Text("SHA-256: ${doc.fileHash.take(20)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = TextMuted)
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.docs_upload_title), fontWeight = FontWeight.Bold, color = TextMain)
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(stringResource(R.string.docs_filename_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryBottomButton(
                    text = stringResource(R.string.docs_upload_btn),
                    onClick = {
                        viewModel.uploadDocument(
                            orderId = firstOrder?.id ?: 1L,
                            orderNumber = firstOrder?.number ?: "TR-2026-0418",
                            typeId = 5L,
                            fileName = fileName.ifBlank { "scan_${System.currentTimeMillis()}.pdf" }
                        )
                    }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

package com.sinorus.tradelite.ui.scanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun ScannerScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onBound: () -> Unit
) {
    val darkBg = Color(0xFF0F172A)
    val darkCard = Color(0xFF1E293B)
    var scannedCode by remember { mutableStateOf("4607012345678") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = Color.White) }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.scanner_title), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.scanner_sub), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            PillBadge(stringResource(R.string.scanner_offline_pill), StatusGreenSoft, StatusGreen)
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0B1120),
            border = BorderStroke(2.dp, BrandBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SINORUS TRADELITE · PL-2026-0917", color = Color(0xFF334155), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Box(modifier = Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(3, 1, 2, 4, 1, 2, 3, 1, 2, 3, 2, 1, 4, 2, 1, 3, 2, 1, 3, 2, 4, 1, 2).forEach { w ->
                                    Box(Modifier.width(w.dp).height(48.dp).background(Color.Black))
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFFEF4444)))
                        }
                        Text(scannedCode, color = Color.Black, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
                Text(stringResource(R.string.scanner_offline_hint), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = darkCard),
            border = BorderStroke(1.dp, Color(0xFF334155))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    PillBadge(stringResource(R.string.scanner_badge), StatusGreenSoft, StatusGreen)
                    Text("EAN-13 · UC-07", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(
                    value = scannedCode,
                    onValueChange = { scannedCode = it },
                    label = { Text(stringResource(R.string.scanner_code_label), color = Color(0xFF94A3B8)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = Color(0xFF475569)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.scanner_batch), color = Color(0xFFE2E8F0), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.scanner_order), color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(4.dp))
        PrimaryBottomButton(
            text = stringResource(R.string.scanner_bind_btn),
            onClick = { viewModel.recordBarcodeScan(scannedCode, onDone = onBound) }
        )
    }
}

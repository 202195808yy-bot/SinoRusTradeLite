package com.sinorus.tradelite.ui.order

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.navigation.Routes

@Composable
fun OrderDetailScreen(onNavigate: (String) -> Unit) {
    val stages = listOf(
        stringResource(R.string.stage_1),
        stringResource(R.string.stage_2),
        stringResource(R.string.stage_3),
        stringResource(R.string.stage_4),
        stringResource(R.string.stage_5),
        stringResource(R.string.stage_6)
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(stringResource(R.string.order_detail_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(onClick = { onNavigate(Routes.SCANNER) }, label = { Text(stringResource(R.string.order_chip_scan), maxLines = 1) })
            AssistChip(onClick = { onNavigate(Routes.TRACKING) }, label = { Text(stringResource(R.string.order_chip_track), maxLines = 1) })
            AssistChip(onClick = { onNavigate(Routes.DOCUMENTS) }, label = { Text(stringResource(R.string.order_chip_docs), maxLines = 1) })
            AssistChip(onClick = { onNavigate(Routes.PAYMENTS) }, label = { Text(stringResource(R.string.order_chip_pay), maxLines = 1) })
        }
        stages.forEach { s ->
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(s, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

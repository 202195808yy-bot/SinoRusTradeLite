package com.sinorus.tradelite.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.TextMuted

@Composable
fun ChatScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.chat_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("RU: Подтвердите дату отгрузки партии PL-2026-0917.", fontWeight = FontWeight.Medium)
                Text("ZH: 请确认批次 PL-2026-0917 的发运日期。", color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

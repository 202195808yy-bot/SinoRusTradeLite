package com.sinorus.tradelite.ui.chat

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
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun ChatScreen(viewModel: TradeAppViewModel) {
    val state by viewModel.uiState.collectAsState()
    val thread = state.threads.firstOrNull()
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.chat_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
                Text(thread?.subject ?: "Deal Chat (RU <-> ZH)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            PillBadge("UC-11", BrandBlueSoft, BrandBlue)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val msgs = thread?.messages.orEmpty()
            msgs.forEach { msg ->
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(msg.senderName ?: "User #${msg.sender}", fontWeight = FontWeight.Bold, color = BrandBlue, style = MaterialTheme.typography.labelMedium)
                            Text("${msg.srcLang} -> ${msg.dstLang}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(msg.bodyOriginal, color = TextMain, fontWeight = FontWeight.Medium)
                        if (!msg.bodyTranslated.isNullOrBlank()) {
                            Text(msg.bodyTranslated, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (msgs.isEmpty()) {
                CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.chat_empty_hint), modifier = Modifier.padding(14.dp), color = TextMuted)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty() && thread != null) {
                        val hasCjk = text.any { it.code in 0x4E00..0x9FFF }
                        viewModel.sendMessage(
                            threadId = thread.id,
                            text = text,
                            srcLang = if (hasCjk) "zh-CN" else "ru-RU",
                            dstLang = if (hasCjk) "ru-RU" else "zh-CN"
                        )
                        draft = ""
                    }
                }
            ) {
                Text(stringResource(R.string.chat_send_btn))
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

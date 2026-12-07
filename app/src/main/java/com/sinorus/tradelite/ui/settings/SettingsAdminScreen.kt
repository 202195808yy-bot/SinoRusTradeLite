package com.sinorus.tradelite.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton

@Composable
fun SettingsAdminScreen(onOpenSync: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val languages = listOf("zh" to "中文", "ru" to "Русский", "en" to "English")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_lang_title), fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.forEach { (code, label) ->
                        FilterChip(
                            selected = currentLang == code,
                            onClick = {
                                if (currentLang != code) {
                                    LocaleHelper.setLanguage(context, code)
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings_notify), modifier = Modifier.padding(14.dp)) }
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings_db), modifier = Modifier.padding(14.dp)) }
        PrimaryBottomButton(text = stringResource(R.string.settings_sync_btn), onClick = onOpenSync)
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings_logout_btn)) }
    }
}

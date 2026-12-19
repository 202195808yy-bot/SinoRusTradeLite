package com.sinorus.tradelite.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizedRole
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun SettingsAdminScreen(
    viewModel: TradeAppViewModel,
    onOpenSync: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val savedUrl by viewModel.baseUrlFlow.collectAsState()
    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    val languages = listOf("zh" to "中文", "ru" to "Русский", "en" to "English")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)

        state.bannerMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        pickBilingualMessage(currentLang, msg),
                        color = StatusGreen,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text("✕", color = StatusGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        session?.let { s ->
            val activeOrg = state.organizations.firstOrNull { it.isActive }
            val localizedCompany = activeOrg?.let { pickByLang(currentLang, it.nameCn, it.nameRu, it.nameRu) } ?: s.companyName
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.fullName, fontWeight = FontWeight.Bold, color = TextMain)
                        PillBadge(localizedRole(s.roleCode), BrandBlueSoft, BrandBlue)
                    }
                    Text(s.login, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text(localizedCompany, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        if (state.organizations.isNotEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.org_switch_title), fontWeight = FontWeight.SemiBold, color = TextMain)
                    state.organizations.forEach { org ->
                        val orgName = pickByLang(currentLang, org.nameCn, org.nameRu, org.nameRu)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (org.isActive) BrandBlueSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!org.isActive) viewModel.switchOrganization(org.companyId)
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(orgName, fontWeight = if (org.isActive) FontWeight.Bold else FontWeight.Medium, color = TextMain, style = MaterialTheme.typography.bodyMedium)
                                    Text("${org.country} · ${localizedRole(org.roleCode)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                if (org.isActive) {
                                    PillBadge(stringResource(R.string.org_current_badge), StatusGreenSoft, StatusGreen)
                                }
                            }
                        }
                    }
                    if (state.permissions.isNotEmpty()) {
                        Text(stringResource(R.string.org_active_permissions), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.permissions.forEach { perm ->
                                PillBadge(perm, BrandBlueSoft, BrandBlue)
                            }
                        }
                    }
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_server_title), fontWeight = FontWeight.SemiBold, color = TextMain)
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { viewModel.setBaseUrl(urlInput) }) {
                    Text(stringResource(R.string.settings_save_reconnect))
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_lang_title), fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.forEach { (code, label) ->
                        FilterChip(
                            selected = currentLang == code,
                            onClick = {
                                if (currentLang != code) {
                                    viewModel.clearBanner()
                                    LocaleHelper.setLanguage(context, code)
                                    viewModel.refreshAll()
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings_db), modifier = Modifier.padding(14.dp)) }
        PrimaryBottomButton(text = stringResource(R.string.settings_sync_btn), onClick = onOpenSync)
        OutlinedButton(
            onClick = {
                viewModel.logout()
                onLogout()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.settings_logout_btn)) }
    }
}

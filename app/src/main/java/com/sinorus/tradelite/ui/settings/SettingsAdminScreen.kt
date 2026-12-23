package com.sinorus.tradelite.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAdminScreen(
    viewModel: TradeAppViewModel,
    onOpenSync: () -> Unit,
    onQuickSwitchAccount: (String) -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val state by viewModel.uiState.collectAsState()
    val session by viewModel.sessionFlow.collectAsState()
    val savedUrl by viewModel.baseUrlFlow.collectAsState()
    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var showServerSettings by remember { mutableStateOf(false) }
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

        // Profile header card with circular initial avatar
        session?.let { s ->
            val activeOrg = state.organizations.firstOrNull { it.isActive }
            val localizedCompany = activeOrg?.let { pickByLang(currentLang, it.nameCn, it.nameRu, it.nameRu) } ?: s.companyName
            val avatarChar = s.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            val countryLabel = activeOrg?.country?.let { localizeCountry(it, currentLang) }.orEmpty()

            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(BrandBlueSoft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avatarChar,
                            color = BrandBlue,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.fullName,
                                fontWeight = FontWeight.Bold,
                                color = TextMain,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            PillBadge(localizedRole(s.roleCode), BrandBlueSoft, BrandBlue)
                        }
                        Text(
                            text = if (countryLabel.isNotBlank()) "$localizedCompany · $countryLabel" else localizedCompany,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.login,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val demoAccounts = listOf(
            Triple("buyer_ivan@tradelite.local", pickByLang(currentLang, "采购商 · Иван", "Закупщик · Иван", "Buyer · Ivan"), pickByLang(currentLang, "弗拉基米尔纺织", "Владимир Текстиль", "Vladimir Textile")),
            Triple("supplier_li@tradelite.local", pickByLang(currentLang, "供应商 · 李伟", "Поставщик · Ли Вэй", "Supplier · Li Wei"), pickByLang(currentLang, "黑龙江纺织", "Хэйлунцзян Текстиль", "Heilongjiang Textile")),
            Triple("supplier_chen@tradelite.local", pickByLang(currentLang, "供应商 · 陈敏", "Поставщик · Чэнь Минь", "Supplier · Chen Min"), pickByLang(currentLang, "深圳华创电子", "Шэньчжэнь Хуачуан", "Shenzhen Huachuang")),
            Triple("supplier_zhang@tradelite.local", pickByLang(currentLang, "供应商 · 张强", "Поставщик · Чжан Цян", "Supplier · Zhang Qiang"), pickByLang(currentLang, "哈尔滨精密机电", "Харбин Машиностроение", "Harbin Machinery")),
            Triple("supplier_wang@tradelite.local", pickByLang(currentLang, "供应商 · 王磊", "Поставщик · Ван Лэй", "Supplier · Wang Lei"), pickByLang(currentLang, "义乌恒通百货", "Иу Хэнтун", "Yiwu Hengtong")),
            Triple("logistics_sergey@tradelite.local", pickByLang(currentLang, "物流 · Сергей", "Логист · Сергей", "Logistics · Sergey"), pickByLang(currentLang, "欧亚跨境物流", "ЕвразияТрансЛогистик", "EurasiaTransLogistics")),
            Triple("customs_elena@tradelite.local", pickByLang(currentLang, "报关代理 · Елена", "Брокер · Елена", "Customs · Elena"), pickByLang(currentLang, "欧亚跨境物流", "ЕвразияТрансЛогистик", "EurasiaTransLogistics")),
            Triple("finance_olga@tradelite.local", pickByLang(currentLang, "财务 · Ольга", "Финансы · Ольга", "Finance · Olga"), pickByLang(currentLang, "弗拉基米尔纺织", "Владимир Текстиль", "Vladimir Textile")),
            Triple("finance_zhou@tradelite.local", pickByLang(currentLang, "财务 · 周敏", "Финансы · Чжоу Минь", "Finance · Zhou Min"), pickByLang(currentLang, "中方共享财务 · 可切企", "Финансы экспорта КНР", "CN Shared Finance")),
            Triple("admin_yao@tradelite.local", pickByLang(currentLang, "管理员 · 严耀", "Админ · Янь Яо", "Admin · Yan Yao"), pickByLang(currentLang, "平台运维中心", "Платформа TradeLite", "TradeLite Platform"))
        )
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = pickByLang(currentLang, "演示账号一键切换", "Быстрое переключение демо-аккаунта", "Quick Demo Account Switch"),
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
                Text(
                    text = pickByLang(currentLang, "点击直接切换角色与企业，无需手动退登输密码", "Нажмите для мгновенного входа без ввода пароля", "Tap to switch role & company without re-entering password"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    demoAccounts.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (email, title, comp) ->
                                val username = email.substringBefore("@")
                                val isCurrent = session?.login.equals(email, ignoreCase = true) ||
                                    session?.login.equals(username, ignoreCase = true)
                                FilterChip(
                                    selected = isCurrent,
                                    onClick = {
                                        if (!isCurrent) onQuickSwitchAccount(email)
                                    },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Column(Modifier.padding(vertical = 3.dp)) {
                                            Text(
                                                title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                comp,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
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
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(orgName, fontWeight = if (org.isActive) FontWeight.Bold else FontWeight.Medium, color = TextMain, style = MaterialTheme.typography.bodyMedium)
                                    Text("${localizeCountry(org.country, currentLang)} · ${localizedRole(org.roleCode)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                if (org.isActive) {
                                    PillBadge(stringResource(R.string.org_current_badge), StatusGreenSoft, StatusGreen)
                                } else {
                                    OutlinedButton(
                                        onClick = { viewModel.switchOrganization(org.companyId) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = pickByLang(currentLang, "切换", "Сменить", "Switch"),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (state.permissions.isNotEmpty()) {
                        Text(stringResource(R.string.org_active_permissions), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.permissions.forEach { perm ->
                                PillBadge(localizePermission(perm, currentLang), BrandBlueSoft, BrandBlue)
                            }
                        }
                    }
                }
            }
        }

        // Language switcher card
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = pickByLang(currentLang, "界面语言", "Язык интерфейса", "Interface Language"),
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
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
                            label = { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }

        // Combined Offline Data & Sync card
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = pickByLang(currentLang, "离线数据与同步", "Офлайн-данные и синхронизация", "Offline Data & Sync"),
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
                Text(
                    text = stringResource(R.string.settings_db),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                PrimaryBottomButton(text = stringResource(R.string.settings_sync_btn), onClick = onOpenSync)
            }
        }

        // Collapsible Advanced Server Settings (hidden by default to prevent accidental edits)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showServerSettings = !showServerSettings },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                        Text(
                            text = pickByLang(currentLang, "高级连接设置（API 地址）", "Расширенные настройки (API)", "Advanced Connection (API)"),
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Icon(
                        imageVector = if (showServerSettings) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextMuted
                    )
                }
                AnimatedVisibility(visible = showServerSettings) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = stringResource(R.string.settings_server_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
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
            }
        }

        OutlinedButton(
            onClick = {
                viewModel.logout()
                onLogout()
            },
            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_logout_btn), fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun localizeCountry(code: String, lang: String): String = when (code.uppercase()) {
    "CN" -> pickByLang(lang, "中国", "Китай", "China")
    "RU" -> pickByLang(lang, "俄罗斯", "Россия", "Russia")
    else -> code
}

private fun localizePermission(code: String, lang: String): String = when (code.lowercase()) {
    "rfq.create" -> pickByLang(lang, "发起询价", "Создание заявки", "Create RFQ")
    "offer.compare" -> pickByLang(lang, "方案比价", "Сравнение КП", "Compare Offers")
    "offer.create" -> pickByLang(lang, "提交报价", "Подача КП", "Submit Offer")
    "order.sign" -> pickByLang(lang, "确认签约", "Подписание заказа", "Sign Orders")
    "order.execute" -> pickByLang(lang, "履约执行", "Исполнение заказа", "Execute Orders")
    "order.customs" -> pickByLang(lang, "清关申报", "Таможенное оформление", "Customs")
    "order.view" -> pickByLang(lang, "查看订单", "Просмотр заказов", "View Orders")
    "document.upload" -> pickByLang(lang, "上传单证", "Загрузка документов", "Upload Docs")
    "document.verify" -> pickByLang(lang, "单证核验", "Проверка документов", "Verify Docs")
    "document.view" -> pickByLang(lang, "查阅单证", "Просмотр документов", "View Docs")
    "shipment.track" -> pickByLang(lang, "轨迹更新", "Обновление трекинга", "Update Tracking")
    "shipment.view" -> pickByLang(lang, "物流追踪", "Просмотр логистики", "View Shipments")
    "barcode.scan" -> pickByLang(lang, "扫码核验", "Сканирование", "Barcode Scan")
    "payment.view" -> pickByLang(lang, "查看账单", "Просмотр оплат", "View Payments")
    "payment.confirm" -> pickByLang(lang, "结算核销", "Подтверждение оплат", "Confirm Payments")
    "chat.send" -> pickByLang(lang, "业务沟通", "Чат по заказам", "Order Chat")
    "offline.sync" -> pickByLang(lang, "离线同步", "Офлайн-синхронизация", "Offline Sync")
    "admin.manage" -> pickByLang(lang, "系统管理", "Администрирование", "System Admin")
    else -> code
}

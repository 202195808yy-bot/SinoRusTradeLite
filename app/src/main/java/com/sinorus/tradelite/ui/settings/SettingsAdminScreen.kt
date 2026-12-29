package com.sinorus.tradelite.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueBorder
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PageBg
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.localizePersonName
import com.sinorus.tradelite.core.localizedRole
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel

private data class DemoAccountOption(
    val email: String,
    val roleLabel: String,
    val personName: String,
    val company: String
)

private val ROLE_CODE_PREFIX_REGEX = Regex("^R\\d+\\s+")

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
    val pushStatus by viewModel.pushStatusFlow.collectAsState()
    val syncQueue by viewModel.syncQueueFlow.collectAsState()
    val pendingSyncCount = syncQueue.count { it.status == "pending" }

    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var showPermissions by remember { mutableStateOf(false) }
    var showDemoDialog by remember { mutableStateOf(false) }
    var showPushDialog by remember { mutableStateOf(false) }
    var editingQuietTarget by remember { mutableStateOf<String?>(null) }
    var showServerSettings by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPushStatus()
    }

    val languages = listOf("zh" to "中文", "ru" to "Русский", "en" to "English")
    val serverHostSummary = savedUrl
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
        .ifBlank { savedUrl }

    val demoAccounts = remember(currentLang) {
        listOf(
            DemoAccountOption(
                email = "buyer_ivan@tradelite.local",
                roleLabel = pickByLang(currentLang, "采购商", "Закупщик", "Buyer"),
                personName = pickByLang(currentLang, "伊万", "Иван", "Ivan"),
                company = pickByLang(currentLang, "弗拉基米尔纺织", "Владимир Текстиль", "Vladimir Textile")
            ),
            DemoAccountOption(
                email = "supplier_li@tradelite.local",
                roleLabel = pickByLang(currentLang, "供应商", "Поставщик", "Supplier"),
                personName = pickByLang(currentLang, "李伟", "Ли Вэй", "Li Wei"),
                company = pickByLang(currentLang, "黑龙江纺织", "Хэйлунцзян Текстиль", "Heilongjiang Textile")
            ),
            DemoAccountOption(
                email = "supplier_chen@tradelite.local",
                roleLabel = pickByLang(currentLang, "供应商", "Поставщик", "Supplier"),
                personName = pickByLang(currentLang, "陈敏", "Чэнь Минь", "Chen Min"),
                company = pickByLang(currentLang, "深圳华创电子", "Шэньчжэнь Хуачуан", "Shenzhen Huachuang")
            ),
            DemoAccountOption(
                email = "supplier_zhang@tradelite.local",
                roleLabel = pickByLang(currentLang, "供应商", "Поставщик", "Supplier"),
                personName = pickByLang(currentLang, "张强", "Чжан Цян", "Zhang Qiang"),
                company = pickByLang(currentLang, "哈尔滨精密机电", "Харбин Машиностроение", "Harbin Machinery")
            ),
            DemoAccountOption(
                email = "supplier_wang@tradelite.local",
                roleLabel = pickByLang(currentLang, "供应商", "Поставщик", "Supplier"),
                personName = pickByLang(currentLang, "王磊", "Ван Лэй", "Wang Lei"),
                company = pickByLang(currentLang, "义乌恒通百货", "Иу Хэнтун", "Yiwu Hengtong")
            ),
            DemoAccountOption(
                email = "logistics_sergey@tradelite.local",
                roleLabel = pickByLang(currentLang, "物流", "Логист", "Logistics"),
                personName = pickByLang(currentLang, "谢尔盖", "Сергей", "Sergey"),
                company = pickByLang(currentLang, "欧亚跨境物流", "ЕвразияТрансЛогистик", "EurasiaTransLogistics")
            ),
            DemoAccountOption(
                email = "customs_elena@tradelite.local",
                roleLabel = pickByLang(currentLang, "报关代理", "Брокер", "Customs"),
                personName = pickByLang(currentLang, "叶莲娜", "Елена", "Elena"),
                company = pickByLang(currentLang, "欧亚跨境物流", "ЕвразияТрансЛогистик", "EurasiaTransLogistics")
            ),
            DemoAccountOption(
                email = "finance_olga@tradelite.local",
                roleLabel = pickByLang(currentLang, "财务", "Финансы", "Finance"),
                personName = pickByLang(currentLang, "奥尔加", "Ольга", "Olga"),
                company = pickByLang(currentLang, "弗拉基米尔纺织", "Владимир Текстиль", "Vladimir Textile")
            ),
            DemoAccountOption(
                email = "finance_zhou@tradelite.local",
                roleLabel = pickByLang(currentLang, "财务", "Финансы", "Finance"),
                personName = pickByLang(currentLang, "周敏", "Чжоу Минь", "Zhou Min"),
                company = pickByLang(currentLang, "中方共享财务 · 可切企", "Финансы экспорта КНР", "CN Shared Finance")
            ),
            DemoAccountOption(
                email = "admin_yao@tradelite.local",
                roleLabel = pickByLang(currentLang, "管理员", "Админ", "Admin"),
                personName = pickByLang(currentLang, "严耀", "Янь Яо", "Yan Yao"),
                company = pickByLang(currentLang, "平台运维中心", "Платформа TradeLite", "TradeLite Platform")
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header row with live connectivity status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextMain
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (state.isOnline) StatusGreenSoft else StatusAmberSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(if (state.isOnline) StatusGreen else StatusAmber, CircleShape)
                    )
                    Text(
                        text = if (state.isOnline) {
                            pickByLang(currentLang, "在线", "Онлайн", "Online")
                        } else {
                            pickByLang(currentLang, "离线", "Офлайн", "Offline")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.isOnline) StatusGreen else StatusAmber
                    )
                }
            }
        }

        state.bannerMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusGreenSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.clearBanner() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = pickBilingualMessage(currentLang, msg),
                        color = StatusGreen,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "✕",
                        color = StatusGreen,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // 2. Profile & Workspace Card
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                session?.let { s ->
                    val activeOrg = state.organizations.firstOrNull { it.isActive }
                    val localizedCompany = activeOrg?.let { pickByLang(currentLang, it.nameCn, it.nameRu, it.nameRu) } ?: s.companyName
                    val displayName = localizePersonName(currentLang, s.fullName)
                    val cleanRole = localizedRole(s.roleCode).replace(ROLE_CODE_PREFIX_REGEX, "")
                    val avatarChar = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                    val countryLabel = activeOrg?.country?.let { localizeCountry(it, currentLang) }.orEmpty()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(BrandBlueSoft, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = avatarChar,
                                color = BrandBlue,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMain,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                PillBadge(cleanRole, BrandBlueSoft, BrandBlue)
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

                // Multi-organization switcher (only shown when user belongs to >1 organizations)
                if (state.organizations.size > 1) {
                    HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = pickByLang(
                                currentLang,
                                "切换关联企业 (${state.organizations.size})",
                                "Смена организации (${state.organizations.size})",
                                "Switch Organization (${state.organizations.size})"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                        state.organizations.forEach { org ->
                            val orgName = pickByLang(currentLang, org.nameCn, org.nameRu, org.nameRu)
                            val cleanOrgRole = localizedRole(org.roleCode).replace(ROLE_CODE_PREFIX_REGEX, "")
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (org.isActive) BrandBlueSoft else PageBg,
                                border = if (org.isActive) BorderStroke(1.dp, BrandBlueBorder) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = orgName,
                                            fontWeight = if (org.isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = TextMain,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${localizeCountry(org.country, currentLang)} · $cleanOrgRole",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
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
                    }
                }

                // Collapsible Role Permissions Disclosure Row
                if (state.permissions.isNotEmpty()) {
                    HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPermissions = !showPermissions }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.org_active_permissions),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = TextMain,
                                modifier = Modifier.weight(1f)
                            )
                            PillBadge(
                                text = pickByLang(
                                    currentLang,
                                    "${state.permissions.size} 项",
                                    "${state.permissions.size}",
                                    "${state.permissions.size}"
                                ),
                                bg = BrandBlueSoft,
                                fg = BrandBlue
                            )
                            Icon(
                                imageVector = if (showPermissions) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        AnimatedVisibility(visible = showPermissions) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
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
        }

        // 3. Preferences Section (above the fold)
        Text(
            text = pickByLang(currentLang, "常用设置", "Основные настройки", "Preferences"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextMuted,
            modifier = Modifier.padding(start = 4.dp)
        )
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Interface Language segmented pill bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsIconBox(Icons.Outlined.Language, BrandBlueSoft, BrandBlue)
                        Text(
                            text = pickByLang(currentLang, "界面语言", "Язык интерфейса", "Interface Language"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain
                        )
                    }
                    Surface(
                        color = PageBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            languages.forEach { (code, label) ->
                                val selected = currentLang == code
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) CardWhite else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, BrandBlueBorder) else null,
                                    shadowElevation = if (selected) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (!selected) {
                                                viewModel.clearBanner()
                                                LocaleHelper.setLanguage(context, code)
                                                viewModel.refreshAll()
                                            }
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) BrandBlue else TextMuted,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

                // Row 2: Offline Cache & Sync
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSync)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsIconBox(Icons.Outlined.CloudSync, BrandBlueSoft, BrandBlue)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = pickByLang(currentLang, "离线缓存与同步", "Офлайн-кэш и синхронизация", "Offline Cache & Sync"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.settings_db),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pendingSyncCount > 0) {
                        PillBadge(
                            text = pickByLang(
                                currentLang,
                                "待同步 $pendingSyncCount",
                                "Очередь: $pendingSyncCount",
                                "$pendingSyncCount pending"
                            ),
                            bg = StatusAmberSoft,
                            fg = StatusAmber
                        )
                    } else {
                        PillBadge(
                            text = pickByLang(currentLang, "已同步", "Синхр. ОК", "Synced"),
                            bg = StatusGreenSoft,
                            fg = StatusGreen
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

                // Row 3: Push Notifications & FCM (UC-12)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.refreshPushStatus()
                            showPushDialog = true
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsIconBox(Icons.Outlined.NotificationsActive, BrandBlueSoft, BrandBlue)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = pickByLang(currentLang, "推送通知与 FCM", "Push-уведомления и FCM", "Push & FCM"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (pushStatus.fcmConfigured && pushStatus.isRealFcmToken) {
                                pickByLang(currentLang, "Firebase FCM 已启用 · tradelite_realtime", "Firebase FCM активен · tradelite_realtime", "Firebase FCM active · tradelite_realtime")
                            } else {
                                pickByLang(currentLang, "WSS 实时推送 + 本地通知（待接入 Firebase）", "WSS + локальные уведомления (без Firebase)", "WSS + local alerts (Firebase ready)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    when {
                        !pushStatus.hasPermission -> PillBadge(
                            text = pickByLang(currentLang, "未授权", "Нет прав", "Off"),
                            bg = StatusAmberSoft,
                            fg = StatusAmber
                        )
                        pushStatus.fcmConfigured && pushStatus.isRealFcmToken -> PillBadge(
                            text = pickByLang(currentLang, "FCM 就绪", "FCM OK", "FCM Ready"),
                            bg = StatusGreenSoft,
                            fg = StatusGreen
                        )
                        else -> PillBadge(
                            text = pickByLang(currentLang, "WSS 推送", "WSS", "WSS"),
                            bg = BrandBlueSoft,
                            fg = BrandBlue
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. Demo & Connection Section
        Text(
            text = pickByLang(currentLang, "演示与连接", "Демо и подключение", "Demo & Connection"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextMuted,
            modifier = Modifier.padding(start = 4.dp)
        )
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Switch Demo Account (opens modal dialog)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDemoDialog = true }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsIconBox(Icons.Outlined.SwitchAccount, BrandBlueSoft, BrandBlue)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = pickByLang(currentLang, "切换体验账号", "Сменить демо-аккаунт", "Switch Demo Account"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pickByLang(currentLang, "支持 10 个角色一键无密切换", "Мгновенный вход под 10 ролями", "Instant switch across 10 role accounts"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PillBadge("10", PageBg, TextMuted)
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

                // Row 2: Collapsible Server Connection
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showServerSettings = !showServerSettings }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsIconBox(Icons.Outlined.Dns, PageBg, TextMuted)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pickByLang(currentLang, "服务器连接", "Подключение к серверу", "Server Connection"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = serverHostSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showServerSettings) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    AnimatedVisibility(visible = showServerSettings) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                label = { Text(stringResource(R.string.settings_server_title)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { viewModel.setBaseUrl(urlInput) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.settings_save_reconnect))
                            }
                        }
                    }
                }
            }
        }

        // 5. Sign Out Button & Version Footer
        Spacer(Modifier.height(2.dp))
        OutlinedButton(
            onClick = { showLogoutConfirm = true },
            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.settings_logout_btn),
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "SinoRus TradeLite · v1.0.0",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 8.dp)
        )
    }

    // Demo Account Picker Dialog
    if (showDemoDialog) {
        AlertDialog(
            onDismissRequest = { showDemoDialog = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = pickByLang(currentLang, "切换体验账号", "Выбор демо-аккаунта", "Switch Demo Account"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(demoAccounts, key = { it.email }) { item ->
                        val username = item.email.substringBefore("@")
                        val isCurrent = session?.login.equals(item.email, ignoreCase = true) ||
                            session?.login.equals(username, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) BrandBlueSoft else PageBg,
                            border = BorderStroke(1.dp, if (isCurrent) BrandBlueBorder else CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showDemoDialog = false
                                    if (!isCurrent) {
                                        onQuickSwitchAccount(item.email)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PillBadge(
                                            text = item.roleLabel,
                                            bg = if (isCurrent) CardWhite else BrandBlueSoft,
                                            fg = BrandBlue
                                        )
                                        Text(
                                            text = item.personName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = item.company,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDemoDialog = false }) {
                    Text(pickByLang(currentLang, "关闭", "Закрыть", "Close"))
                }
            }
        )
    }

    // Push & FCM Settings Dialog (UC-12 / N9)
    if (showPushDialog) {
        AlertDialog(
            onDismissRequest = { showPushDialog = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = pickByLang(currentLang, "推送通知与 FCM（UC-12）", "Push-уведомления и FCM (UC-12)", "Push & FCM Settings"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PageBg,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = pickByLang(
                                    currentLang,
                                    "通道：tradelite_realtime · ${if (pushStatus.tokenSynced) "Token 已同步" else "待同步"}",
                                    "Канал: tradelite_realtime · ${if (pushStatus.tokenSynced) "Токен синхр." else "Не синхр."}",
                                    "Channel: tradelite_realtime · ${if (pushStatus.tokenSynced) "Synced" else "Pending"}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextMain
                            )
                            Text(
                                text = if (pushStatus.fcmConfigured && pushStatus.isRealFcmToken) {
                                    pickByLang(currentLang, "模式：Firebase FCM 真机推送", "Режим: Firebase FCM", "Mode: Firebase FCM")
                                } else {
                                    pickByLang(
                                        currentLang,
                                        "模式：WSS + 本地通知（放入 app/google-services.json 自动升级）",
                                        "Режим: WSS + локально (добавьте google-services.json для FCM)",
                                        "Mode: WSS + Local (add app/google-services.json for FCM)"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            if (pushStatus.tokenPreview.isNotBlank()) {
                                Text(
                                    text = "Token: ${pushStatus.tokenPreview}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            if (!pushStatus.subscribedTopic.isNullOrBlank()) {
                                Text(
                                    text = "Topic: ${pushStatus.subscribedTopic}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandBlue
                                )
                            }
                        }
                    }

                    if (!pushStatus.hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(pickByLang(currentLang, "授予系统通知权限", "Разрешить уведомления", "Allow Notifications"))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            pickByLang(currentLang, "聊天消息推送", "Сообщения чата", "Chat Messages"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMain
                        )
                        Switch(
                            checked = pushStatus.notifyMessages,
                            onCheckedChange = { viewModel.setNotifyMessages(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            pickByLang(currentLang, "订单与单证提醒", "Заказы и документы", "Orders & Docs"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMain
                        )
                        Switch(
                            checked = pushStatus.notifyOrders,
                            onCheckedChange = { viewModel.setNotifyOrders(it) }
                        )
                    }
                    val quietRangeLabel = "${formatMinutesOfDay(pushStatus.quietStartMinutes)} – ${formatMinutesOfDay(pushStatus.quietEndMinutes)}"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pickByLang(currentLang, "免打扰时段", "Тихие часы", "Quiet Hours"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMain
                            )
                            Text(
                                pickByLang(
                                    currentLang,
                                    "$quietRangeLabel 静音",
                                    "$quietRangeLabel без уведомлений",
                                    "Silent $quietRangeLabel"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = pushStatus.quietHoursEnabled,
                            onCheckedChange = { viewModel.setQuietHoursEnabled(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PageBg,
                            border = BorderStroke(1.dp, if (pushStatus.quietHoursEnabled) BrandBlueBorder else CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editingQuietTarget = "start" }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = pickByLang(currentLang, "开始时间", "Начало", "Start"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = formatMinutesOfDay(pushStatus.quietStartMinutes),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pushStatus.quietHoursEnabled) BrandBlue else TextMain
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PageBg,
                            border = BorderStroke(1.dp, if (pushStatus.quietHoursEnabled) BrandBlueBorder else CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editingQuietTarget = "end" }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = pickByLang(currentLang, "结束时间", "Конец", "End"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = formatMinutesOfDay(pushStatus.quietEndMinutes),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pushStatus.quietHoursEnabled) BrandBlue else TextMain
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.syncPushTokenNow() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                pickByLang(currentLang, "同步 Token", "Синхр. токен", "Sync Token"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Button(
                            onClick = {
                                if (!pushStatus.hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestPushNotification()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                pickByLang(currentLang, "测试通知", "Тест", "Test Alert"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPushDialog = false }) {
                    Text(pickByLang(currentLang, "关闭", "Закрыть", "Close"))
                }
            }
        )
    }

    val target = editingQuietTarget
    if (target != null) {
        val isStart = target == "start"
        QuietHoursTimePickerDialog(
            title = if (isStart) {
                pickByLang(currentLang, "设置免打扰开始时间", "Начало тихих часов", "Quiet Hours Start")
            } else {
                pickByLang(currentLang, "设置免打扰结束时间", "Конец тихих часов", "Quiet Hours End")
            },
            initialMinutes = if (isStart) pushStatus.quietStartMinutes else pushStatus.quietEndMinutes,
            lang = currentLang,
            onDismiss = { editingQuietTarget = null },
            onConfirm = { pickedMinutes ->
                if (isStart) {
                    viewModel.setQuietHoursRange(pickedMinutes, pushStatus.quietEndMinutes)
                } else {
                    viewModel.setQuietHoursRange(pushStatus.quietStartMinutes, pickedMinutes)
                }
                if (!pushStatus.quietHoursEnabled) {
                    viewModel.setQuietHoursEnabled(true)
                }
                editingQuietTarget = null
            }
        )
    }

    // Logout Confirmation Dialog
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = pickByLang(currentLang, "确认退出登录", "Выйти из аккаунта?", "Sign Out?"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMain
                )
            },
            text = {
                Text(
                    text = if (pendingSyncCount > 0) {
                        pickByLang(
                            currentLang,
                            "当前还有 $pendingSyncCount 条离线记录待同步，退出后需重新登录同步。确定要退出吗？",
                            "В очереди осталось $pendingSyncCount несинхронизированных записей. После выхода потребуется повторный вход. Выйти?",
                            "You have $pendingSyncCount pending offline items to sync. Sign out anyway?"
                        )
                    } else {
                        pickByLang(
                            currentLang,
                            "确定要退出当前账号并返回登录页吗？",
                            "Вы действительно хотите выйти и вернуться на экран входа?",
                            "Are you sure you want to sign out and return to the login screen?"
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMain
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        viewModel.logout()
                        onLogout()
                    }
                ) {
                    Text(
                        text = pickByLang(currentLang, "退出登录", "Выйти", "Sign Out"),
                        color = StatusRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(
                        text = pickByLang(currentLang, "取消", "Отмена", "Cancel"),
                        color = TextMuted
                    )
                }
            }
        )
    }
}

@Composable
private fun SettingsIconBox(
    icon: ImageVector,
    bg: Color,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(bg, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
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

private fun formatMinutesOfDay(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 1439)
    val h = clamped / 60
    val m = clamped % 60
    return String.format("%02d:%02d", h, m)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursTimePickerDialog(
    title: String,
    initialMinutes: Int,
    lang: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val clamped = initialMinutes.coerceIn(0, 1439)
    val pickerState = rememberTimePickerState(
        initialHour = clamped / 60,
        initialMinute = clamped % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextMain
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = pickerState)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(pickByLang(lang, "取消", "Отмена", "Cancel"))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour * 60 + pickerState.minute) }) {
                Text(pickByLang(lang, "确定", "Готово", "OK"))
            }
        }
    )
}

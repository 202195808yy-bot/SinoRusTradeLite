package com.sinorus.tradelite.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.localizePersonName
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import kotlinx.coroutines.delay

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val cachedSession by viewModel.cachedOfflineSessionFlow.collectAsState()
    val savedBaseUrl by viewModel.baseUrlFlow.collectAsState()

    val languages = listOf("zh" to "中文", "ru" to "Русский", "en" to "English")
    val demoRoles = remember(currentLang) {
        listOf(
            Triple("buyer_ivan@tradelite.local", pickByLang(currentLang, "采购商 · 伊万", "Закупщик · Иван", "Buyer · Ivan"), pickByLang(currentLang, "弗拉基米尔纺织", "Владимир Текстиль", "Vladimir Textile")),
            Triple("supplier_li@tradelite.local", pickByLang(currentLang, "供应商 · 李伟", "Поставщик · Ли Вэй", "Supplier · Li Wei"), pickByLang(currentLang, "黑龙江纺织", "Хэйлунцзян Текстиль", "Heilongjiang Textile")),
            Triple("supplier_chen@tradelite.local", pickByLang(currentLang, "供应商 · 陈敏", "Поставщик · Чэнь Минь", "Supplier · Chen Min"), pickByLang(currentLang, "深圳华创电子", "Шэньчжэнь Хуачуан", "Shenzhen Huachuang")),
            Triple("supplier_zhang@tradelite.local", pickByLang(currentLang, "供应商 · 张强", "Поставщик · Чжан Цян", "Supplier · Zhang Qiang"), pickByLang(currentLang, "哈尔滨精密机电", "Харбин Машиностроение", "Harbin Machinery")),
            Triple("supplier_wang@tradelite.local", pickByLang(currentLang, "供应商 · 王磊", "Поставщик · Ван Лэй", "Supplier · Wang Lei"), pickByLang(currentLang, "义乌恒通百货", "Иу Хэнтун", "Yiwu Hengtong")),
            Triple("logistics_sergey@tradelite.local", pickByLang(currentLang, "物流 · 谢尔盖", "Логист · Сергей", "Logistics · Sergey"), pickByLang(currentLang, "欧亚跨境物流", "ЕвразияТрансЛогистик", "EurasiaTransLogistics")),
            Triple("customs_elena@tradelite.local", pickByLang(currentLang, "报关代理 · 叶莲娜", "Брокер · Елена", "Customs · Elena"), pickByLang(currentLang, "欧亚跨境物流", "ЕвразияТрансЛогистик", "EurasiaTransLogistics")),
            Triple("finance_olga@tradelite.local", pickByLang(currentLang, "财务 · 奥尔加", "Финансы · Ольга", "Finance · Olga"), pickByLang(currentLang, "弗拉基米尔纺织", "Владимир Текстиль", "Vladimir Textile")),
            Triple("finance_zhou@tradelite.local", pickByLang(currentLang, "财务 · 周敏", "Финансы · Чжоу Минь", "Finance · Zhou Min"), pickByLang(currentLang, "中方共享财务 · 可切企", "Финансы экспорта КНР", "CN Shared Finance")),
            Triple("admin_yao@tradelite.local", pickByLang(currentLang, "管理员 · 严耀", "Админ · Янь Яо", "Admin · Yan Yao"), pickByLang(currentLang, "平台运维中心", "Платформа TradeLite", "TradeLite Platform"))
        )
    }

    var email by remember { mutableStateOf("buyer_ivan@tradelite.local") }
    var password by remember { mutableStateOf("TradeLite2026!") }
    var passwordVisible by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var otpCooldown by remember { mutableIntStateOf(0) }
    var useOtpMode by remember { mutableStateOf(false) }
    var serverUrl by remember(savedBaseUrl) { mutableStateOf(savedBaseUrl) }
    var showDemoAccounts by remember { mutableStateOf(false) }
    var showServerConfig by remember { mutableStateOf(false) }

    LaunchedEffect(otpCooldown) {
        if (otpCooldown > 0) {
            delay(1000L)
            otpCooldown -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    languages.forEach { (code, label) ->
                        val selected = currentLang == code
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) BrandBlue else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (!selected) {
                                        viewModel.clearFeedback()
                                        LocaleHelper.setLanguage(context, code)
                                    }
                                }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color.White else TextMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BrandBlue,
            shadowElevation = 4.dp,
            modifier = Modifier.size(56.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_mark),
                contentDescription = "SinoRus TradeLite",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(10.dp))
        Text("SinoRus TradeLite", color = TextMain, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.login_subtitle),
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.login_card_title), color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }

                // Password / One-Time Code (OTP) mode switcher
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useOtpMode,
                        onClick = {
                            useOtpMode = false
                            viewModel.clearFeedback()
                        },
                        label = { Text(stringResource(R.string.login_tab_password), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = useOtpMode,
                        onClick = {
                            useOtpMode = true
                            viewModel.clearFeedback()
                        },
                        label = { Text(stringResource(R.string.login_tab_otp), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.login_email_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!useOtpMode) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.login_password_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    tint = TextMuted
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { if (it.length <= 6) otpCode = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.login_otp_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            enabled = otpCooldown == 0 && !uiState.isLoading,
                            onClick = {
                                viewModel.updateBaseUrl(serverUrl)
                                otpCooldown = 60
                                viewModel.requestOtp(email) { demo -> otpCode = demo }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (otpCooldown > 0) {
                                    pickByLang(currentLang, "${otpCooldown}秒", "${otpCooldown}с", "${otpCooldown}s")
                                } else {
                                    stringResource(R.string.login_send_otp)
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.login_attempt_hint),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )

                uiState.otpInfo?.let { info ->
                    val displayInfo = pickBilingualMessage(currentLang, info)
                    Surface(shape = RoundedCornerShape(10.dp), color = StatusGreenSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(displayInfo, color = StatusGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
                uiState.error?.let { err ->
                    val displayErr = pickBilingualMessage(currentLang, err)
                    Surface(shape = RoundedCornerShape(10.dp), color = StatusRedSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(displayErr, color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                PrimaryBottomButton(
                    text = when {
                        uiState.isLoading -> stringResource(R.string.connecting_label)
                        useOtpMode -> stringResource(R.string.login_otp_button)
                        else -> stringResource(R.string.login_button)
                    },
                    onClick = {
                        viewModel.updateBaseUrl(serverUrl)
                        if (useOtpMode) {
                            viewModel.verifyOtp(email, otpCode, onLoginSuccess)
                        } else {
                            viewModel.login(email, password, onLoginSuccess)
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        CleanWhiteCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                viewModel.updateBaseUrl(serverUrl)
                viewModel.quickUnlockCachedSession(email, password, onLoginSuccess)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(38.dp).background(StatusGreenSoft, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.login_biometric), color = TextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    val bioSub = cachedSession?.let { cs ->
                        val cachedName = localizePersonName(currentLang, cs.fullName)
                        pickByLang(
                            currentLang,
                            "已缓存：$cachedName · 支持断网快捷进入",
                            "Кэш: $cachedName · быстрый офлайн-вход",
                            "Cached: $cachedName · offline quick unlock"
                        )
                    } ?: stringResource(R.string.login_bio_sub)
                    Text(bioSub, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Collapsible utility row for Demo Accounts & Server Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showDemoAccounts,
                onClick = {
                    showDemoAccounts = !showDemoAccounts
                    if (showDemoAccounts) showServerConfig = false
                },
                leadingIcon = { Icon(Icons.Outlined.PeopleOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                trailingIcon = {
                    Icon(
                        if (showDemoAccounts) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(stringResource(R.string.login_demo_accounts), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = showServerConfig,
                onClick = {
                    showServerConfig = !showServerConfig
                    if (showServerConfig) showDemoAccounts = false
                },
                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                trailingIcon = {
                    Icon(
                        if (showServerConfig) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(stringResource(R.string.login_server_settings), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(visible = showDemoAccounts) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pickByLang(
                            currentLang,
                            "点击角色自动填入账号密码，再点上方「登录」即可切换",
                            "Нажмите на роль для автозаполнения логина и пароля",
                            "Tap a role to auto-fill email & password"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    demoRoles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (loginAddr, title, org) ->
                                val isSelected = email.equals(loginAddr, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        email = loginAddr
                                        password = "TradeLite2026!"
                                        viewModel.clearFeedback()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) BrandBlueSoft else CardWhite,
                                    border = BorderStroke(1.dp, if (isSelected) BrandBlue else CardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) BrandBlue else TextMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = org,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showServerConfig) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = {
                            serverUrl = it
                            viewModel.updateBaseUrl(it)
                        },
                        label = { Text(stringResource(R.string.server_url_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            viewModel.updateBaseUrl(serverUrl)
                            viewModel.checkServerHealth()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.ping_api_btn), style = MaterialTheme.typography.labelMedium)
                    }
                    uiState.healthStatus?.let { ok ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusGreenSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = ok,
                                color = StatusGreen,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.login_version),
            color = TextMuted,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
    }
}

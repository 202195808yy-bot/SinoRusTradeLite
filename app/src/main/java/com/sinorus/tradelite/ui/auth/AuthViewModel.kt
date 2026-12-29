package com.sinorus.tradelite.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.data.TradeRepository
import com.sinorus.tradelite.core.localizeThrowable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val healthStatus: String? = null,
    val otpInfo: String? = null,
    val demoOtp: String? = null,
    val isLoggedIn: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: TradeRepository
) : ViewModel() {

    val baseUrlFlow = repo.baseUrlFlow
    val sessionFlow = repo.sessionFlow
    val cachedOfflineSessionFlow = repo.cachedOfflineSessionFlow

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private fun localized(zh: String, ru: String, en: String): String = when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> zh
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> ru
        else -> en
    }

    fun updateBaseUrl(url: String) {
        repo.setBaseUrl(url)
        _uiState.update { it.copy(healthStatus = null, error = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(error = null, otpInfo = null, healthStatus = null) }
    }

    fun checkServerHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.checkHealth()
                .onSuccess { msg ->
                    val status = localized(
                        zh = "服务连接正常：$msg",
                        ru = "Сервер доступен: $msg",
                        en = "Online: $msg"
                    )
                    _uiState.update { it.copy(isLoading = false, healthStatus = status) }
                }
                .onFailure { err ->
                    val msg = localizeThrowable(
                        LocaleHelper.currentLang.value,
                        err,
                        localized("无法连接服务器，请检查网络或服务器地址", "Сервер недоступен", "Server unreachable")
                    )
                    _uiState.update { it.copy(isLoading = false, healthStatus = null, error = msg) }
                }
        }
    }

    fun login(login: String, password: String, onSuccess: () -> Unit) {
        if (login.isBlank() || password.isBlank()) {
            _uiState.update {
                it.copy(
                    error = localized(
                        zh = "请输入账号/工作邮箱和密码",
                        ru = "Введите логин/email и пароль",
                        en = "Enter login/email and password"
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.login(login, password)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = localizeThrowable(
                                LocaleHelper.currentLang.value,
                                err,
                                localized("登录失败，请检查账号或密码", "Ошибка входа", "Login failed")
                            )
                        )
                    }
                }
        }
    }

    fun quickUnlockCachedSession(login: String, password: String, onSuccess: () -> Unit) {
        val restored = repo.restoreCachedSessionOffline()
        if (restored != null) {
            _uiState.update { it.copy(isLoading = false, error = null, isLoggedIn = true) }
            onSuccess()
        } else {
            login(login, password, onSuccess)
        }
    }

    fun requestOtp(login: String, onDemoOtp: (String) -> Unit = {}) {
        if (login.isBlank()) {
            _uiState.update {
                it.copy(
                    error = localized(
                        zh = "请先输入账号或工作邮箱",
                        ru = "Сначала введите логин или рабочий email",
                        en = "Enter login or work email first"
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, otpInfo = null) }
            repo.requestOtp(login)
                .onSuccess { resp ->
                    val demo = resp.demoOtp
                    if (!demo.isNullOrBlank()) onDemoOtp(demo)
                    val infoText = buildString {
                        append(resp.detail)
                        if (!demo.isNullOrBlank()) {
                            append(
                                localized(
                                    zh = "（演示验证码：$demo）",
                                    ru = " (Демо-код: $demo)",
                                    en = " [Demo: $demo]"
                                )
                            )
                        }
                    }
                    _uiState.update { it.copy(isLoading = false, otpInfo = infoText, demoOtp = demo) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = localizeThrowable(
                                LocaleHelper.currentLang.value,
                                err,
                                localized("验证码发送失败", "Не удалось отправить код", "OTP request failed")
                            )
                        )
                    }
                }
        }
    }

    fun verifyOtp(login: String, otpCode: String, onSuccess: () -> Unit) {
        if (login.isBlank() || otpCode.isBlank()) {
            _uiState.update {
                it.copy(
                    error = localized(
                        zh = "请输入账号/邮箱和 6 位验证码",
                        ru = "Введите логин/email и 6-значный код",
                        en = "Enter login/email and 6-digit OTP code"
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.verifyOtp(login, otpCode)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = localizeThrowable(
                                LocaleHelper.currentLang.value,
                                err,
                                localized("验证码校验失败", "Ошибка проверки кода", "OTP verify failed")
                            )
                        )
                    }
                }
        }
    }
}

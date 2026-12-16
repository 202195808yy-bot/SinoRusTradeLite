package com.sinorus.tradelite.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinorus.tradelite.core.data.TradeRepository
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

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun updateBaseUrl(url: String) {
        repo.setBaseUrl(url)
        _uiState.update { it.copy(healthStatus = null, error = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(error = null, otpInfo = null) }
    }

    fun checkServerHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.checkHealth()
                .onSuccess { msg -> _uiState.update { it.copy(isLoading = false, healthStatus = "Online: $msg") } }
                .onFailure { err -> _uiState.update { it.copy(isLoading = false, healthStatus = null, error = "Server unreachable: ${err.message}") } }
        }
    }

    fun login(login: String, password: String, onSuccess: () -> Unit) {
        if (login.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(error = "Enter login/email and password") }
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
                            error = err.message ?: "Login failed"
                        )
                    }
                }
        }
    }

    fun requestOtp(login: String, onDemoOtp: (String) -> Unit = {}) {
        if (login.isBlank()) {
            _uiState.update { it.copy(error = "Enter login or work email first") }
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
                        if (!demo.isNullOrBlank()) append(" [Demo: $demo]")
                    }
                    _uiState.update { it.copy(isLoading = false, otpInfo = infoText, demoOtp = demo) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "OTP request failed") }
                }
        }
    }

    fun verifyOtp(login: String, otpCode: String, onSuccess: () -> Unit) {
        if (login.isBlank() || otpCode.isBlank()) {
            _uiState.update { it.copy(error = "Enter login/email and 6-digit OTP code") }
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
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "OTP verify failed") }
                }
        }
    }
}

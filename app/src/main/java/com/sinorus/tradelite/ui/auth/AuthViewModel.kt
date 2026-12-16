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
            _uiState.update { it.copy(error = "Enter login and password") }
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
                            error = "Login failed (${err.message}). Check Django server URL."
                        )
                    }
                }
        }
    }
}

package com.example.ui.screens.login

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.ApiResult
import com.example.core.network.HealthStatus
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginPortalMode(val label: String) {
    AUTO("Auto"),
    STAFF("Staff / Admin"),
    STUDENT("Student")
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val portalMode: LoginPortalMode = LoginPortalMode.AUTO,
    val isPasswordVisible: Boolean = false,
    val rememberSession: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val healthStatus: HealthStatus? = null,
    val isCheckingHealth: Boolean = true
) {
    fun effectiveStudentLogin(): Boolean {
        return when (portalMode) {
            LoginPortalMode.STUDENT -> true
            LoginPortalMode.STAFF -> false
            LoginPortalMode.AUTO -> email.trim().isNotBlank() && !email.contains("@")
        }
    }
}

class LoginViewModel(
    private val repository: AcademyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        checkBackendHealth()
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onPortalModeChange(mode: LoginPortalMode) {
        _uiState.update { it.copy(portalMode = mode, errorMessage = null) }
    }

    fun onRememberSessionChange(remember: Boolean) {
        _uiState.update { it.copy(rememberSession = remember) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun checkBackendHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingHealth = true) }
            when (val res = repository.getHealth()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(healthStatus = res.data, isCheckingHealth = false)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        healthStatus = HealthStatus(isHealthy = false, status = "Offline"),
                        isCheckingHealth = false
                    )
                }
            }
        }
    }

    fun signIn() {
        val current = _uiState.value
        if (current.isLoading) return
        val identifier = current.email.trim()
        val password = current.password

        if (identifier.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Please enter your Student ID, registered phone number, or staff email.")
            }
            return
        }

        val useStudentAuth = current.effectiveStudentLogin()
        if (!useStudentAuth && !Patterns.EMAIL_ADDRESS.matcher(identifier).matches()) {
            _uiState.update {
                it.copy(errorMessage = "Please enter a valid staff email address.")
            }
            return
        }
        if (useStudentAuth && identifier.length < 2) {
            _uiState.update {
                it.copy(errorMessage = "Please enter a valid Student ID or registered phone number.")
            }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = if (useStudentAuth) {
                repository.studentLogin(
                    studentId = identifier,
                    password = password,
                    rememberSession = current.rememberSession
                )
            } else {
                repository.login(
                    email = identifier,
                    password = password,
                    rememberSession = current.rememberSession
                )
            }
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    class Factory(private val repository: AcademyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(repository) as T
        }
    }
}

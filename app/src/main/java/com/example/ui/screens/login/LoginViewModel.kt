package com.example.ui.screens.login

import android.util.Patterns
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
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

enum class LoginErrorType {
    EMPTY_IDENTIFIER,
    INVALID_EMAIL,
    INVALID_STUDENT_ID,
    EMPTY_PASSWORD,
    INVALID_CREDENTIALS,
    PENDING_APPROVAL,
    INACTIVE_ACCOUNT,
    LOCKED_OUT,
    OFFLINE,
    SERVER_ERROR
}

sealed interface LoginAuthState {
    data object Idle : LoginAuthState
    data object Loading : LoginAuthState
    data class Error(val type: LoginErrorType, val rawMessage: String) : LoginAuthState
    data class Success(val role: String) : LoginAuthState
}

@Immutable
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val portalMode: LoginPortalMode = LoginPortalMode.AUTO,
    val isPasswordVisible: Boolean = false,
    val rememberSession: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val errorType: LoginErrorType? = null,
    val authState: LoginAuthState = LoginAuthState.Idle,
    val failedAttempts: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
    val healthStatus: HealthStatus? = null,
    val isCheckingHealth: Boolean = true,
    val isLanguageSheetOpen: Boolean = false,
    val isSupportSheetOpen: Boolean = false
) {
    fun effectiveStudentLogin(): Boolean {
        return when (portalMode) {
            LoginPortalMode.STUDENT -> true
            LoginPortalMode.STAFF -> false
            LoginPortalMode.AUTO -> email.trim().isNotBlank() && !email.contains("@")
        }
    }

    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean =
        lockedUntilEpochMs > nowMs
}

class LoginViewModel(
    private val repository: AcademyRepository,
    private val savedStateHandle: SavedStateHandle? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(email = savedStateHandle?.get<String>(KEY_IDENTIFIER).orEmpty())
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        checkBackendHealth()
    }

    fun onEmailChange(value: String) {
        savedStateHandle?.set(KEY_IDENTIFIER, value)
        _uiState.update {
            it.copy(
                email = value,
                errorMessage = null,
                errorType = null,
                authState = if (it.authState is LoginAuthState.Error) LoginAuthState.Idle else it.authState
            )
        }
    }

    fun onPasswordChange(value: String) {
        // Password is intentionally NEVER stored in SavedStateHandle.
        _uiState.update {
            it.copy(
                password = value,
                errorMessage = null,
                errorType = null,
                authState = if (it.authState is LoginAuthState.Error) LoginAuthState.Idle else it.authState
            )
        }
    }

    fun onPortalModeChange(mode: LoginPortalMode) {
        _uiState.update {
            it.copy(
                portalMode = mode,
                errorMessage = null,
                errorType = null,
                authState = LoginAuthState.Idle
            )
        }
    }

    fun onRememberSessionChange(remember: Boolean) {
        _uiState.update { it.copy(rememberSession = remember) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun openLanguageSheet() {
        _uiState.update { it.copy(isLanguageSheetOpen = true) }
    }

    fun dismissLanguageSheet() {
        _uiState.update { it.copy(isLanguageSheetOpen = false) }
    }

    fun openSupportSheet() {
        _uiState.update { it.copy(isSupportSheetOpen = true) }
    }

    fun dismissSupportSheet() {
        _uiState.update { it.copy(isSupportSheetOpen = false) }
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

        val now = clockMs()
        if (current.isLockedOut(now)) {
            setError(
                type = LoginErrorType.LOCKED_OUT,
                message = "Too many attempts. Please wait 5 minutes before trying again."
            )
            return
        }

        val rawIdentifier = current.email.trim()
        val identifier = normalizeIdentifier(rawIdentifier)
        val password = current.password

        if (rawIdentifier.isBlank()) {
            setError(
                type = LoginErrorType.EMPTY_IDENTIFIER,
                message = "Please enter your Student ID, registered phone number, or staff email."
            )
            return
        }

        val useStudentAuth = current.effectiveStudentLogin()
        if (!useStudentAuth && !Patterns.EMAIL_ADDRESS.matcher(identifier).matches()) {
            setError(
                type = LoginErrorType.INVALID_EMAIL,
                message = "Please enter a valid staff email address."
            )
            return
        }
        if (useStudentAuth && identifier.length < 2) {
            setError(
                type = LoginErrorType.INVALID_STUDENT_ID,
                message = "Please enter a valid Student ID or registered phone number."
            )
            return
        }
        if (password.isBlank()) {
            setError(
                type = LoginErrorType.EMPTY_PASSWORD,
                message = "Please enter your password."
            )
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    errorType = null,
                    authState = LoginAuthState.Loading
                )
            }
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
                    val role = result.data.resolvedRole().name
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            failedAttempts = 0,
                            lockedUntilEpochMs = 0L,
                            errorMessage = null,
                            errorType = null,
                            authState = LoginAuthState.Success(role = role)
                        )
                    }
                }
                is ApiResult.Error -> {
                    val mappedType = classifyLoginError(result.message)
                    val isCredentialFailure = mappedType == LoginErrorType.INVALID_CREDENTIALS
                    val nextAttempts = if (isCredentialFailure) current.failedAttempts + 1 else current.failedAttempts
                    val triggeredLockout = nextAttempts >= MAX_FAILED_ATTEMPTS || mappedType == LoginErrorType.LOCKED_OUT
                    val finalType = if (triggeredLockout) LoginErrorType.LOCKED_OUT else mappedType
                    val lockUntil = if (triggeredLockout) clockMs() + LOCKOUT_DURATION_MS else current.lockedUntilEpochMs

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            failedAttempts = if (triggeredLockout) 0 else nextAttempts,
                            lockedUntilEpochMs = lockUntil,
                            errorMessage = result.message,
                            errorType = finalType,
                            authState = LoginAuthState.Error(finalType, result.message)
                        )
                    }
                }
            }
        }
    }

    private fun setError(type: LoginErrorType, message: String) {
        _uiState.update {
            it.copy(
                errorMessage = message,
                errorType = type,
                authState = LoginAuthState.Error(type, message)
            )
        }
    }

    companion object {
        private const val KEY_IDENTIFIER = "login_identifier"
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 5 * 60 * 1000L

        /**
         * Normalizes Ethiopian mobile formats only when input looks like a phone number;
         * preserves emails and numeric Student IDs verbatim.
         */
        fun normalizeIdentifier(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.contains("@")) return trimmed
            val compact = trimmed.replace(" ", "").replace("-", "")
            return when {
                compact.matches(Regex("^\\+251[79]\\d{8}$")) -> compact
                compact.matches(Regex("^251[79]\\d{8}$")) -> "+$compact"
                else -> trimmed
            }
        }

        fun classifyLoginError(raw: String): LoginErrorType {
            val m = raw.lowercase()
            return when {
                m.contains("pending") || m.contains("approval") || m.contains("awaiting") ->
                    LoginErrorType.PENDING_APPROVAL
                m.contains("inactive") || m.contains("disabled") || m.contains("suspended") ->
                    LoginErrorType.INACTIVE_ACCOUNT
                m.contains("too many") || m.contains("rate limit") || m.contains("locked") || m.contains("blocked") ->
                    LoginErrorType.LOCKED_OUT
                m.contains("offline") || m.contains("network") || m.contains("timeout") ||
                    m.contains("unable to resolve") || m.contains("no address") || m.contains("connection") ->
                    LoginErrorType.OFFLINE
                m.contains("invalid") || m.contains("credential") || m.contains("password") ||
                    m.contains("user not found") || m.contains("wrong") || m.contains("incorrect") ||
                    m.contains("unauthorized") || m.contains("401") ->
                    LoginErrorType.INVALID_CREDENTIALS
                else -> LoginErrorType.SERVER_ERROR
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val savedStateHandle: SavedStateHandle? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(repository, savedStateHandle) as T
        }
    }
}

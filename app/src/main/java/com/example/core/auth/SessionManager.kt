package com.example.core.auth

import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.RolePermissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class AuthState {
    data object Restoring : AuthState()
    data class Unauthenticated(val bannerMessage: String? = null) : AuthState()
    data class Authenticated(val session: AdminSession) : AuthState()
}

class SessionManager(
    private val tokenStorage: TokenStorage
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionMutex = Mutex()
    private val sessionEpoch = AtomicLong(0L)
    private var initRestoreJob: Job? = null

    private val _authState = MutableStateFlow<AuthState>(AuthState.Restoring)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    val ethiopianCalendarEnabled: StateFlow<Boolean> = tokenStorage
        .observeEthiopianCalendarEnabled()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), true)

    val languageCode: StateFlow<String> = tokenStorage
        .observeLanguageCode()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), "en")

    val onboardingCompleted: StateFlow<Boolean> = tokenStorage
        .observeOnboardingCompleted()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), true)

    val themeMode: StateFlow<String> = tokenStorage
        .observeThemeMode()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), "system")

    val notificationPreferences: StateFlow<NotificationPreferences> = tokenStorage
        .observeNotificationPreferences()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), NotificationPreferences())

    val biometricUnlockEnabled: StateFlow<Boolean> = tokenStorage
        .observeBiometricUnlockEnabled()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), false)

    @Volatile
    private var cachedToken: String? = null

    init {
        initRestoreJob = scope.launch {
            sessionMutex.withLock {
                restoreSessionLocked()
            }
        }
    }

    suspend fun restoreSession() {
        initRestoreJob?.cancel()
        sessionMutex.withLock {
            restoreSessionLocked()
        }
    }

    private suspend fun restoreSessionLocked() {
        val restored = runCatching { tokenStorage.loadSession() }.getOrNull()
        if (restored != null && !isSessionExpired(restored) && restored.isAccountActiveAndVerified()) {
            sessionEpoch.incrementAndGet()
            cachedToken = restored.token
            _authState.value = AuthState.Authenticated(restored)
        } else {
            if (restored != null) {
                runCatching { tokenStorage.clearSession() }
            }
            cachedToken = null
            _authState.value = AuthState.Unauthenticated()
        }
    }

    fun currentToken(): String? = cachedToken

    fun currentSession(): AdminSession? = (_authState.value as? AuthState.Authenticated)?.session

    fun currentRole(): AcademyRole = currentSession()?.resolvedRole() ?: AcademyRole.UNKNOWN

    fun currentPermissions(): RolePermissions = RolePermissions.forRole(currentRole())

    suspend fun onLoginSuccess(session: AdminSession, rememberSession: Boolean = true) {
        initRestoreJob?.cancel()
        sessionMutex.withLock {
            sessionEpoch.incrementAndGet()
            if (isSessionExpired(session) || !session.isAccountActiveAndVerified()) {
                cachedToken = null
                runCatching { tokenStorage.clearSession() }
                val reason = when {
                    !session.isAccountActiveStatus() ->
                        "Account is ${session.accountStatus.ifBlank { "inactive" }}. Contact Academy Administration."
                    session.resolvedRole() == AcademyRole.UNKNOWN ->
                        "Access denied: your account role is unrecognized."
                    else -> "Unable to verify your account identity. Please sign in again."
                }
                _authState.value = AuthState.Unauthenticated(bannerMessage = reason)
                return
            }
            cachedToken = session.token
            if (rememberSession) {
                runCatching { tokenStorage.saveSession(session) }
            } else {
                runCatching { tokenStorage.clearSession() }
            }
            _authState.value = AuthState.Authenticated(session)
        }
    }

    suspend fun logout(message: String? = null) {
        initRestoreJob?.cancel()
        sessionMutex.withLock {
            sessionEpoch.incrementAndGet()
            cachedToken = null
            runCatching { tokenStorage.clearSession() }
            _authState.value = AuthState.Unauthenticated(bannerMessage = message)
        }
    }

    fun onTokenExpired() {
        initRestoreJob?.cancel()
        val capturedEpoch = sessionEpoch.get()
        cachedToken = null
        val expiredState = AuthState.Unauthenticated(
            bannerMessage = "Your session has expired. Please sign in again."
        )
        _authState.value = expiredState
        scope.launch {
            sessionMutex.withLock {
                if (sessionEpoch.get() == capturedEpoch) {
                    cachedToken = null
                    runCatching { tokenStorage.clearSession() }
                    _authState.value = expiredState
                }
            }
        }
    }

    fun clearBannerMessage() {
        val current = _authState.value
        if (current is AuthState.Unauthenticated && current.bannerMessage != null) {
            _authState.value = AuthState.Unauthenticated(bannerMessage = null)
        }
    }

    suspend fun setEthiopianCalendarEnabled(enabled: Boolean) {
        tokenStorage.setEthiopianCalendarEnabled(enabled)
    }

    suspend fun setLanguageCode(languageCode: String) {
        tokenStorage.setLanguageCode(languageCode)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        tokenStorage.setOnboardingCompleted(completed)
    }

    suspend fun setThemeMode(mode: String) {
        tokenStorage.setThemeMode(mode)
    }

    suspend fun setNotificationPreferences(prefs: NotificationPreferences) {
        tokenStorage.setNotificationPreferences(prefs)
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        tokenStorage.setBiometricUnlockEnabled(enabled)
    }

    suspend fun saveAcademyBankConfig(
        bankName: String,
        bankAccountNumber: String,
        bankAccountHolder: String
    ) {
        val cleanName = bankName.trim()
        val cleanNum = bankAccountNumber.trim()
        val cleanHolder = bankAccountHolder.trim()
        if (cleanName.isBlank() && cleanNum.isBlank()) return
        runCatching {
            tokenStorage.saveAcademyBankConfig(
                com.example.core.network.AcademyBankAccountRequest(
                    bankName = cleanName,
                    bankAccountNumber = cleanNum,
                    bankAccountHolder = cleanHolder
                )
            )
        }
    }

    suspend fun loadAcademyBankConfig(): com.example.core.network.AcademyBankAccountRequest? {
        return runCatching { tokenStorage.loadAcademyBankConfig() }.getOrNull()
    }

    private fun isSessionExpired(session: AdminSession): Boolean {
        val expiresAt = session.expiresAtMillis ?: return false
        return System.currentTimeMillis() >= expiresAt
    }
}

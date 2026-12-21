package com.example.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.auth.SessionManager
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.HealthStatus
import com.example.core.network.RolePermissions
import com.example.core.network.TelegramPairCode
import com.example.data.AcademyRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.UNKNOWN),
    val ethiopianCalendar: EthiopianCalendarInfo? = null,
    val calendarError: String? = null,
    val healthStatus: HealthStatus? = null,
    val isGeneratingPairCode: Boolean = false,
    val telegramPairCode: TelegramPairCode? = null,
    val pairCodeError: String? = null
)

class SettingsViewModel(
    private val repository: AcademyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(permissions = sessionManager.currentPermissions())
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val ethiopianCalendarEnabled: StateFlow<Boolean> = sessionManager.ethiopianCalendarEnabled
    val languageCode: StateFlow<String> = sessionManager.languageCode
    val themeMode: StateFlow<String> = sessionManager.themeMode

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    calendarError = null,
                    permissions = sessionManager.currentPermissions()
                )
            }
            val calDeferred = async { repository.getEthiopianCalendar() }
            val healthDeferred = async { repository.getHealth() }

            val calResult = calDeferred.await()
            val healthResult = healthDeferred.await()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    ethiopianCalendar = (calResult as? ApiResult.Success)?.data ?: it.ethiopianCalendar ?: EthiopianCalendarHelper.today(),
                    calendarError = (calResult as? ApiResult.Error)?.message,
                    healthStatus = (healthResult as? ApiResult.Success)?.data
                        ?: HealthStatus(isHealthy = false, status = "Unreachable")
                )
            }
        }
    }

    fun generateTelegramPairCode() {
        val currentPermissions = sessionManager.currentPermissions()
        _uiState.update { it.copy(permissions = currentPermissions) }
        if (!currentPermissions.canPairAdminTelegram) {
            _uiState.update {
                it.copy(
                    isGeneratingPairCode = false,
                    pairCodeError = "Access denied. Only ADMIN accounts can generate a Telegram admin pairing code."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingPairCode = true, pairCodeError = null) }
            when (val res = repository.generateTelegramPairCode()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingPairCode = false,
                            telegramPairCode = res.data,
                            pairCodeError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingPairCode = false,
                            pairCodeError = res.message
                        )
                    }
                }
            }
        }
    }

    fun toggleEthiopianCalendar(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setEthiopianCalendarEnabled(enabled)
        }
    }

    fun toggleLanguage(code: String) {
        viewModelScope.launch {
            sessionManager.setLanguageCode(code)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            sessionManager.setThemeMode(mode)
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.logout()
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, sessionManager) as T
        }
    }
}

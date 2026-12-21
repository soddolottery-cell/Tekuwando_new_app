package com.example.ui.screens.fees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.FeeAuditEntry
import com.example.core.network.FeeSettings
import com.example.core.network.RolePermissions
import com.example.core.network.ScheduleFeeRequest
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class FeeSettingsUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isSavingBank: Boolean = false,
    val canManageFeeSettings: Boolean = true,
    val settings: FeeSettings? = null,
    val auditEntries: List<FeeAuditEntry> = emptyList(),
    val ethiopianCalendar: com.example.core.network.EthiopianCalendarInfo? = null,
    val newFeeInput: String = "",
    val effectiveDateInput: String = "",
    val reasonInput: String = "",
    val feeValidationError: String? = null,
    val dateValidationError: String? = null,
    val bankNameInput: String = "",
    val bankAccountNumberInput: String = "",
    val bankAccountHolderInput: String = "",
    val bankValidationError: String? = null,
    val bankSuccessMessage: String? = null,
    val bankErrorMessage: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class FeeSettingsViewModel(
    private val repository: AcademyRepository,
    private val currentTimeProvider: () -> Long = { System.currentTimeMillis() },
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FeeSettingsUiState(canManageFeeSettings = permissions.canManageFeeSettings)
    )
    val uiState: StateFlow<FeeSettingsUiState> = _uiState.asStateFlow()

    init {
        loadFeeSettings()
    }

    fun loadFeeSettings() {
        if (!permissions.canViewFeeSettings) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Access denied. Your role cannot view fee settings."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val calResult = repository.getEthiopianCalendar()
            val ethCal = (calResult as? ApiResult.Success)?.data
            val bankResult = runCatching { repository.getAdminBankSettings() }.getOrNull()
            val extraBank = (bankResult as? ApiResult.Success)?.data
            when (val res = repository.getFeeSettingsWithAudit()) {
                is ApiResult.Success -> {
                    val (rawSettings, audit) = res.data
                    val settings = rawSettings.copy(
                        bankName = rawSettings.bankName.ifBlank { extraBank?.bankName.orEmpty() },
                        bankAccountNumber = rawSettings.bankAccountNumber.ifBlank { extraBank?.bankAccountNumber.orEmpty() },
                        bankAccountHolder = rawSettings.bankAccountHolder.ifBlank { extraBank?.bankAccountHolder.orEmpty() }
                    )
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            settings = settings,
                            auditEntries = audit,
                            ethiopianCalendar = ethCal ?: current.ethiopianCalendar,
                            bankNameInput = settings.bankName.ifBlank { current.bankNameInput },
                            bankAccountNumberInput = settings.bankAccountNumber.ifBlank { current.bankAccountNumberInput },
                            bankAccountHolderInput = settings.bankAccountHolder.ifBlank { current.bankAccountHolderInput },
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            ethiopianCalendar = ethCal ?: it.ethiopianCalendar,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun onNewFeeChange(value: String) = _uiState.update {
        it.copy(
            newFeeInput = value,
            feeValidationError = null,
            errorMessage = null,
            successMessage = null
        )
    }

    fun onEffectiveDateChange(value: String) {
        val trimmed = value.trim()
        val dateErr = if (trimmed.isNotEmpty()) validateFutureDate(trimmed) else null
        _uiState.update {
            it.copy(
                effectiveDateInput = value,
                dateValidationError = dateErr,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun onReasonChange(value: String) = _uiState.update {
        it.copy(reasonInput = value, errorMessage = null, successMessage = null)
    }

    fun onBankNameChange(value: String) = _uiState.update {
        it.copy(bankNameInput = value, bankValidationError = null, bankErrorMessage = null, bankSuccessMessage = null)
    }

    fun onBankAccountNumberChange(value: String) = _uiState.update {
        it.copy(bankAccountNumberInput = value, bankValidationError = null, bankErrorMessage = null, bankSuccessMessage = null)
    }

    fun onBankAccountHolderChange(value: String) = _uiState.update {
        it.copy(bankAccountHolderInput = value, bankValidationError = null, bankErrorMessage = null, bankSuccessMessage = null)
    }

    fun saveAcademyBankAccount() {
        if (!permissions.canManageFeeSettings) {
            _uiState.update {
                it.copy(bankErrorMessage = "Access denied. Only ADMIN accounts can update academy bank details.")
            }
            return
        }
        val current = _uiState.value
        if (current.isSavingBank) return
        val bankName = current.bankNameInput.trim()
        val bankNum = current.bankAccountNumberInput.trim()
        val bankHolder = current.bankAccountHolderInput.trim()
        if (bankName.isBlank()) {
            val msg = "Enter the academy bank name (e.g. Commercial Bank of Ethiopia)."
            _uiState.update { it.copy(bankValidationError = msg, bankErrorMessage = msg) }
            return
        }
        if (bankNum.length < 4) {
            val msg = "Enter a valid academy bank account number."
            _uiState.update { it.copy(bankValidationError = msg, bankErrorMessage = msg) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingBank = true, bankValidationError = null, bankErrorMessage = null, bankSuccessMessage = null)
            }
            when (val res = repository.updateAcademyBankAccount(AcademyBankAccountRequest(bankName, bankNum, bankHolder))) {
                is ApiResult.Success -> {
                    val savedName = res.data.bankName.ifBlank { bankName }
                    val savedNum = res.data.bankAccountNumber.ifBlank { bankNum }
                    val savedHolder = res.data.bankAccountHolder.ifBlank { bankHolder }
                    _uiState.update { state ->
                        val prevSettings = state.settings ?: FeeSettings(currentFee = res.data.currentFee)
                        state.copy(
                            isSavingBank = false,
                            settings = prevSettings.copy(
                                bankName = savedName,
                                bankAccountNumber = savedNum,
                                bankAccountHolder = savedHolder
                            ),
                            bankNameInput = savedName,
                            bankAccountNumberInput = savedNum,
                            bankAccountHolderInput = savedHolder,
                            bankSuccessMessage = "Academy bank payment details updated for all students."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSavingBank = false, bankErrorMessage = res.message) }
                }
            }
        }
    }

    fun validateMonthlyFee(rawInput: String): Long? {
        val trimmed = rawInput.trim()
        val wholeAmount = trimmed.toLongOrNull() ?: return null
        return wholeAmount.takeIf { it in 1L..100000L }
    }

    fun scheduleFeeChange() {
        if (!permissions.canManageFeeSettings) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can schedule fee changes.")
            }
            return
        }
        val current = _uiState.value
        if (current.isSubmitting) return

        val wholeAmount = validateMonthlyFee(current.newFeeInput)
        if (wholeAmount == null) {
            val msg = "Monthly fee must be a whole number between 1 and 100000 ETB."
            _uiState.update {
                it.copy(
                    feeValidationError = msg,
                    errorMessage = msg
                )
            }
            return
        }
        val amount = wholeAmount.toDouble()
        val currentFee = current.settings?.currentFee
        if (currentFee != null && amount == currentFee) {
            val msg = "New monthly fee must differ from the current monthly fee."
            _uiState.update {
                it.copy(
                    feeValidationError = msg,
                    errorMessage = msg
                )
            }
            return
        }

        val dateInput = current.effectiveDateInput.trim()
        val dateError = validateFutureDate(dateInput)
        if (dateError != null) {
            _uiState.update {
                it.copy(
                    dateValidationError = dateError,
                    errorMessage = dateError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    dateValidationError = null,
                    errorMessage = null,
                    successMessage = null
                )
            }
            val result = repository.scheduleFeeChange(
                ScheduleFeeRequest(
                    newFee = amount,
                    effectiveDate = dateInput,
                    reason = current.reasonInput.trim()
                )
            )
            when (result) {
                is ApiResult.Success -> {
                    val interimSettings = mergePatchSafely(
                        previous = _uiState.value.settings,
                        patch = result.data,
                        isCancellation = false
                    )
                    _uiState.update {
                        it.copy(
                            settings = interimSettings,
                            newFeeInput = "",
                            effectiveDateInput = "",
                            reasonInput = "",
                            feeValidationError = null,
                            dateValidationError = null
                        )
                    }
                    when (val reload = repository.getFeeSettingsWithAudit()) {
                        is ApiResult.Success -> {
                            val (authoritative, audit) = reload.data
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    settings = mergePatchSafely(
                                        previous = interimSettings,
                                        patch = authoritative,
                                        isCancellation = false
                                    ),
                                    auditEntries = audit,
                                    errorMessage = null,
                                    successMessage = "Future fee change scheduled. Server activation occurs on $dateInput."
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    settings = interimSettings,
                                    errorMessage = "Fee update saved, but refreshing latest settings failed: ${reload.message}"
                                )
                            }
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun cancelPendingChange() {
        if (!permissions.canManageFeeSettings) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can cancel pending fee changes.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val result = repository.cancelPendingFeeChange()) {
                is ApiResult.Success -> {
                    val interimSettings = mergePatchSafely(
                        previous = _uiState.value.settings,
                        patch = result.data,
                        isCancellation = true
                    )
                    _uiState.update { it.copy(settings = interimSettings) }
                    when (val reload = repository.getFeeSettingsWithAudit()) {
                        is ApiResult.Success -> {
                            val (authoritative, audit) = reload.data
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    settings = mergePatchSafely(
                                        previous = interimSettings,
                                        patch = authoritative,
                                        isCancellation = true
                                    ),
                                    auditEntries = audit,
                                    errorMessage = null,
                                    successMessage = "Pending fee change cancelled."
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    settings = interimSettings,
                                    errorMessage = "Pending change cancelled, but refreshing latest settings failed: ${reload.message}"
                                )
                            }
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    private fun mergePatchSafely(
        previous: FeeSettings?,
        patch: FeeSettings,
        isCancellation: Boolean
    ): FeeSettings {
        val safeCurrentFee = if (patch.currentFee > 0.0) {
            patch.currentFee
        } else {
            previous?.currentFee ?: patch.currentFee
        }
        val safeCurrency = patch.currency.ifBlank { previous?.currency ?: "ETB" }
        val safeUpdatedAt = patch.updatedAt.ifBlank { previous?.updatedAt.orEmpty() }
        val safeUpdatedBy = patch.updatedBy.ifBlank { previous?.updatedBy.orEmpty() }
        val safePending = if (isCancellation && patch.pendingChange == null) {
            null
        } else {
            patch.pendingChange ?: if (isCancellation) null else previous?.pendingChange
        }
        return FeeSettings(
            currentFee = safeCurrentFee,
            currency = safeCurrency,
            updatedAt = safeUpdatedAt,
            updatedBy = safeUpdatedBy,
            pendingChange = safePending,
            bankName = patch.bankName.ifBlank { previous?.bankName.orEmpty() },
            bankAccountNumber = patch.bankAccountNumber.ifBlank { previous?.bankAccountNumber.orEmpty() },
            bankAccountHolder = patch.bankAccountHolder.ifBlank { previous?.bankAccountHolder.orEmpty() }
        )
    }

    fun validateFutureDate(rawDate: String): String? {
        if (rawDate.isBlank()) {
            return "Select an effective date (YYYY-MM-DD)."
        }
        val regex = Regex("""^\d{4}-\d{2}-\d{2}$""")
        if (!regex.matches(rawDate)) {
            return "Use YYYY-MM-DD format (for example, 2026-12-01)."
        }

        val addisTz = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = addisTz
        }
        val parsed = runCatching { formatter.parse(rawDate) }.getOrNull()
            ?: return "Invalid calendar date. Please enter a real date."

        val selectedCal = Calendar.getInstance(addisTz).apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayCal = Calendar.getInstance(addisTz).apply {
            timeInMillis = currentTimeProvider()
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (!selectedCal.after(todayCal)) {
            return "Effective date must be a future date (after today). Future changes cannot be activated early."
        }
        return null
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FeeSettingsViewModel(repository, permissions = permissions) as T
        }
    }
}

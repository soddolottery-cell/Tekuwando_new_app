package com.example.ui.screens.admin.banks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.BankAccountItem
import com.example.core.network.BankAccountRequest
import com.example.core.network.RolePermissions
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BankAccountDraft(
    val editingAccountId: String? = null,
    val bankName: String = "",
    val accountNumber: String = "",
    val accountHolder: String = "",
    val isActive: Boolean = true
)

data class AdminBankAccountsUiState(
    val canManageBankAccounts: Boolean = true,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val accounts: List<BankAccountItem> = emptyList(),
    val showEditorDialog: Boolean = false,
    val draft: BankAccountDraft = BankAccountDraft(),
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AdminBankAccountsViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminBankAccountsUiState(canManageBankAccounts = permissions.canManageFeeSettings)
    )
    val uiState: StateFlow<AdminBankAccountsUiState> = _uiState.asStateFlow()

    init {
        loadAccounts()
    }

    fun loadAccounts() {
        if (!permissions.canManageFeeSettings) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Access denied. Only ADMIN accounts can manage academy bank accounts."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getAdminPaymentAccounts()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            accounts = res.data,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun openAddDialog() {
        if (!permissions.canManageFeeSettings) return
        _uiState.update {
            it.copy(
                showEditorDialog = true,
                draft = BankAccountDraft(
                    accountHolder = it.accounts.firstOrNull()?.accountHolder ?: "Biruk Taekwondo Academy",
                    isActive = true
                ),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun openEditDialog(account: BankAccountItem) {
        if (!permissions.canManageFeeSettings) return
        _uiState.update {
            it.copy(
                showEditorDialog = true,
                draft = BankAccountDraft(
                    editingAccountId = account.id,
                    bankName = account.bankName,
                    accountNumber = account.accountNumber,
                    accountHolder = account.accountHolder,
                    isActive = account.isActive
                ),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(showEditorDialog = false, errorMessage = null) }
    }

    fun updateDraft(transform: (BankAccountDraft) -> BankAccountDraft) {
        _uiState.update { it.copy(draft = transform(it.draft), errorMessage = null) }
    }

    fun saveDraft() {
        if (_uiState.value.isSaving) return
        if (!permissions.canManageFeeSettings) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can save bank accounts.")
            }
            return
        }
        val d = _uiState.value.draft
        val cleanBank = d.bankName.trim()
        val cleanNumber = d.accountNumber.trim()
        val cleanHolder = d.accountHolder.trim()

        if (cleanBank.length < 2) {
            _uiState.update { it.copy(errorMessage = "Enter a valid bank or wallet name.") }
            return
        }
        if (cleanNumber.length < 5) {
            _uiState.update { it.copy(errorMessage = "Enter a valid account number (at least 5 characters).") }
            return
        }
        if (cleanHolder.length < 2) {
            _uiState.update { it.copy(errorMessage = "Enter the account holder name.") }
            return
        }

        val editingId = d.editingAccountId?.takeIf { it.isNotBlank() }
        val request = BankAccountRequest(
            bankName = cleanBank,
            accountNumber = cleanNumber,
            accountHolder = cleanHolder,
            isActive = d.isActive
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            val result = if (editingId != null) {
                repository.updateAdminPaymentAccount(editingId, request)
            } else {
                repository.createAdminPaymentAccount(request)
            }
            when (result) {
                is ApiResult.Success -> {
                    val refreshed = when (val listRes = repository.getAdminPaymentAccounts()) {
                        is ApiResult.Success -> listRes.data
                        is ApiResult.Error -> {
                            val current = _uiState.value.accounts
                            val updated = result.data
                            if (editingId != null) {
                                current.map { if (it.id == editingId) updated else it }
                            } else {
                                current + updated
                            }
                        }
                    }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showEditorDialog = false,
                            accounts = refreshed,
                            successMessage = if (editingId != null) {
                                "Updated ${cleanBank} account details."
                            } else {
                                "Added ${cleanBank} to academy bank accounts."
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun toggleAccountActive(account: BankAccountItem) {
        if (_uiState.value.isSaving || account.id.isBlank()) return
        if (!permissions.canManageFeeSettings) return

        val nextActive = !account.isActive
        val request = BankAccountRequest(
            bankName = account.bankName,
            accountNumber = account.accountNumber,
            accountHolder = account.accountHolder,
            isActive = nextActive
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            when (val res = repository.updateAdminPaymentAccount(account.id, request)) {
                is ApiResult.Success -> {
                    val refreshed = when (val listRes = repository.getAdminPaymentAccounts()) {
                        is ApiResult.Success -> listRes.data
                        is ApiResult.Error -> _uiState.value.accounts.map {
                            if (it.id == account.id) it.copy(isActive = nextActive) else it
                        }
                    }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            accounts = refreshed,
                            successMessage = if (nextActive) {
                                "${account.bankName} is now active for student payments."
                            } else {
                                "${account.bankName} deactivated and hidden from students."
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = res.message)
                    }
                }
            }
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminBankAccountsViewModel(repository, permissions) as T
        }
    }
}

package com.example.ui.screens.parent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.auth.SessionManager
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.LinkedChildSummary
import com.example.core.network.ParentPortalData
import com.example.core.network.RolePermissions
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ParentPortalUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val data: ParentPortalData? = null,
    val selectedChildId: String = "",
    val backendGapNotice: String? = null,
    val errorMessage: String? = null
) {
    fun selectedChild(): LinkedChildSummary? {
        val list = data?.children.orEmpty()
        if (list.isEmpty()) return null
        return list.firstOrNull { it.student.studentId == selectedChildId } ?: list.first()
    }
}

class ParentPortalViewModel(
    private val repository: AcademyRepository,
    private val sessionManager: SessionManager,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.PARENT)
) : ViewModel() {

    private val _uiState = MutableStateFlow(ParentPortalUiState())
    val uiState: StateFlow<ParentPortalUiState> = _uiState.asStateFlow()

    val languageCode: StateFlow<String> = sessionManager.languageCode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = sessionManager.languageCode.value
    )

    val themeMode: StateFlow<String> = sessionManager.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = sessionManager.themeMode.value
    )

    init {
        loadPortal(isRefresh = false)
    }

    fun loadPortal(isRefresh: Boolean = true) {
        if (!permissions.isParent || !permissions.canViewLinkedChildren) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = "Access denied. Parent / Guardian account required."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, errorMessage = null, backendGapNotice = null)
                else it.copy(isLoading = true, errorMessage = null, backendGapNotice = null)
            }

            when (val res = repository.getParentPortal()) {
                is ApiResult.Success -> {
                    val children = res.data.children
                    val nextSelected = _uiState.value.selectedChildId
                        .takeIf { id -> children.any { it.student.studentId == id } }
                        ?: children.firstOrNull()?.student?.studentId.orEmpty()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            data = res.data,
                            selectedChildId = nextSelected,
                            backendGapNotice = null,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    val isBackendGap = res.statusCode == 501 ||
                        res.message.contains("not yet enabled", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            backendGapNotice = if (isBackendGap) res.message else null,
                            errorMessage = if (isBackendGap) null else res.message
                        )
                    }
                }
            }
        }
    }

    fun selectChild(studentId: String) {
        _uiState.update { it.copy(selectedChildId = studentId) }
    }

    fun setLanguage(languageCode: String) {
        viewModelScope.launch { sessionManager.setLanguageCode(languageCode) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { sessionManager.setThemeMode(mode) }
    }

    fun logout() {
        viewModelScope.launch { sessionManager.logout() }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val sessionManager: SessionManager,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.PARENT)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ParentPortalViewModel(repository, sessionManager, permissions) as T
        }
    }
}

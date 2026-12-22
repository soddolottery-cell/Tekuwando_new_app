package com.example.ui.screens.onboarding

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.example.core.i18n.AcademyLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class OnboardingUiState(
    val currentPage: Int = 0,
    val totalPages: Int = 3,
    val isLanguageSheetOpen: Boolean = false,
    val isCompleted: Boolean = false,
    val lastLanguageChangeNotice: AcademyLanguage? = null
) {
    val isLastPage: Boolean get() = currentPage >= totalPages - 1
}

/**
 * State-hoisted ViewModel for the 3-slide first-run Onboarding flow.
 * Keeps paging, sheet visibility, and completion state testable without UI dependencies.
 */
class OnboardingViewModel(
    initialPage: Int = 0
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(currentPage = initialPage.coerceIn(0, 2))
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onPageSettled(page: Int) {
        val clamped = page.coerceIn(0, _uiState.value.totalPages - 1)
        _uiState.update { it.copy(currentPage = clamped) }
    }

    fun onNext(): Int {
        val state = _uiState.value
        if (state.isLastPage) {
            _uiState.update { it.copy(isCompleted = true) }
            return state.currentPage
        }
        val next = state.currentPage + 1
        _uiState.update { it.copy(currentPage = next) }
        return next
    }

    fun onBack(): Int? {
        val current = _uiState.value.currentPage
        if (current <= 0) return null
        val prev = current - 1
        _uiState.update { it.copy(currentPage = prev) }
        return prev
    }

    fun onSkip() {
        _uiState.update { it.copy(isCompleted = true) }
    }

    fun onComplete() {
        _uiState.update { it.copy(isCompleted = true) }
    }

    fun onOpenLanguageSheet() {
        _uiState.update { it.copy(isLanguageSheetOpen = true) }
    }

    fun onDismissLanguageSheet() {
        _uiState.update { it.copy(isLanguageSheetOpen = false) }
    }

    fun onLanguageChanged(language: AcademyLanguage) {
        _uiState.update {
            it.copy(
                isLanguageSheetOpen = false,
                lastLanguageChangeNotice = language
            )
        }
    }

    fun clearLanguageNotice() {
        _uiState.update { it.copy(lastLanguageChangeNotice = null) }
    }
}

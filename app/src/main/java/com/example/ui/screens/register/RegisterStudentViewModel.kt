package com.example.ui.screens.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.JsonParsers
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

private val DOB_FORMAT_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

private fun isValidIsoDate(raw: String): Boolean {
    if (!DOB_FORMAT_REGEX.matches(raw)) return false
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        fmt.parse(raw) != null
    } catch (_: ParseException) {
        false
    }
}

data class RegisterStudentUiState(
    val canRegisterStudents: Boolean = true,
    val fullName: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: String = "MALE",
    val emergencyContact: String = "",
    val emergencyPhone: String = "",
    val weightKgInput: String = "",
    val notes: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val registeredStudent: Student? = null
)

class RegisterStudentViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RegisterStudentUiState(canRegisterStudents = permissions.canRegisterStudents)
    )
    val uiState: StateFlow<RegisterStudentUiState> = _uiState.asStateFlow()

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, errorMessage = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phone = v, errorMessage = null) }
    fun onDateOfBirthChange(v: String) = _uiState.update { it.copy(dateOfBirth = v, errorMessage = null) }
    fun onGenderChange(v: String) = _uiState.update {
        it.copy(gender = JsonParsers.normalizeGenderForApi(v), errorMessage = null)
    }
    fun onEmergencyContactChange(v: String) = _uiState.update { it.copy(emergencyContact = v, errorMessage = null) }
    fun onEmergencyPhoneChange(v: String) = _uiState.update { it.copy(emergencyPhone = v, errorMessage = null) }
    fun onWeightKgChange(v: String) = _uiState.update { it.copy(weightKgInput = v, errorMessage = null) }
    fun onNotesChange(v: String) = _uiState.update { it.copy(notes = v, errorMessage = null) }

    fun resetForAnother() {
        _uiState.value = RegisterStudentUiState(canRegisterStudents = permissions.canRegisterStudents)
    }

    fun submit() {
        if (_uiState.value.isSubmitting) return
        if (!permissions.canRegisterStudents) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Your role does not permit registering new students.")
            }
            return
        }
        val s = _uiState.value
        val trimmedName = s.fullName.trim()
        val trimmedPhone = s.phone.trim()
        val trimmedDob = s.dateOfBirth.trim()
        val trimmedEmergencyContact = s.emergencyContact.trim()
        val trimmedEmergencyPhone = s.emergencyPhone.trim()
        val trimmedNotes = s.notes.trim()
        val trimmedWeight = s.weightKgInput.trim()
        val parsedWeight = if (trimmedWeight.isNotBlank()) trimmedWeight.toDoubleOrNull() else null
        when {
            trimmedName.length !in 2..100 -> {
                _uiState.update { it.copy(errorMessage = "Student name must be 2–100 characters.") }
                return
            }
            trimmedPhone.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Phone number is required.") }
                return
            }
            trimmedDob.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Date of birth is required (YYYY-MM-DD).") }
                return
            }
            !isValidIsoDate(trimmedDob) -> {
                _uiState.update { it.copy(errorMessage = "Enter a valid date of birth (YYYY-MM-DD).") }
                return
            }
            trimmedEmergencyContact.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Emergency contact name is required.") }
                return
            }
            trimmedEmergencyPhone.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Emergency contact phone is required.") }
                return
            }
            trimmedWeight.isNotBlank() && (parsedWeight == null || parsedWeight <= 0.0 || parsedWeight > 250.0) -> {
                _uiState.update { it.copy(errorMessage = "Enter a valid optional weight in kg (1–250).") }
                return
            }
        }

        val normalizedGender = JsonParsers.normalizeGenderForApi(s.gender)
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.registerStudent(
                RegisterStudentRequest(
                    fullName = trimmedName,
                    phone = trimmedPhone,
                    dateOfBirth = trimmedDob,
                    gender = normalizedGender,
                    emergencyContact = trimmedEmergencyContact,
                    emergencyPhone = trimmedEmergencyPhone,
                    notes = trimmedNotes,
                    weightKg = parsedWeight
                )
            )
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            registeredStudent = result.data,
                            errorMessage = null
                        )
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

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RegisterStudentViewModel(repository, permissions) as T
        }
    }
}

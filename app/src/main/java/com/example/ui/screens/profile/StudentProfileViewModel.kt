package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.JsonParsers
import com.example.core.network.PaymentSubmission
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.core.network.UpdateStudentRequest
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

private val PROFILE_DOB_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

private fun isValidProfileIsoDate(raw: String): Boolean {
    if (!PROFILE_DOB_REGEX.matches(raw)) return false
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        fmt.parse(raw) != null
    } catch (_: ParseException) {
        false
    }
}

data class StudentEditDraft(
    val fullName: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: String = "MALE",
    val belt: String = "White Belt",
    val trainingGroup: String = "",
    val status: StudentStatus = StudentStatus.ACTIVE,
    val emergencyContact: String = "",
    val emergencyPhone: String = "",
    val notes: String = ""
)

data class StudentProfileUiState(
    val isLoading: Boolean = true,
    val student: Student? = null,
    val canEditStudent: Boolean = true,
    val canToggleStatus: Boolean = true,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val isTogglingStatus: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val draft: StudentEditDraft = StudentEditDraft(),
    val errorMessage: String? = null,
    val saveSuccessMessage: String? = null,
    val paymentHistory: List<PaymentSubmission> = emptyList(),
    val isLoadingRecords: Boolean = false
)

class StudentProfileViewModel(
    private val studentId: String,
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudentProfileUiState(
            canEditStudent = permissions.canEditStudents,
            canToggleStatus = permissions.canToggleStudentStatus
        )
    )
    val uiState: StateFlow<StudentProfileUiState> = _uiState.asStateFlow()

    init {
        loadStudent()
    }

    fun loadStudent() {
        if (!permissions.canViewStudents) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Access denied. Your role cannot view student directory profiles."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getStudent(studentId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            student = res.data,
                            draft = res.data.toDraft(),
                            errorMessage = null
                        )
                    }
                    if (permissions.canReviewPayments) {
                        loadStudentPaymentHistory(res.data.studentId)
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

    private fun loadStudentPaymentHistory(targetStudentId: String) {
        val lookupId = targetStudentId.ifBlank { studentId }.trim()
        if (lookupId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRecords = true) }
            when (val res = repository.getPaymentSubmissions()) {
                is ApiResult.Success -> {
                    val filtered = res.data.filter { sub ->
                        sub.studentId.equals(lookupId, ignoreCase = true) ||
                            sub.beneficiaryStudentId.equals(lookupId, ignoreCase = true) ||
                            sub.payerStudentId.equals(lookupId, ignoreCase = true)
                    }
                    _uiState.update { it.copy(isLoadingRecords = false, paymentHistory = filtered) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoadingRecords = false) }
                }
            }
        }
    }

    fun startEditing() {
        if (!permissions.canEditStudents) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can edit student records.")
            }
            return
        }
        val current = _uiState.value.student ?: return
        _uiState.update {
            it.copy(
                isEditing = true,
                draft = current.toDraft(),
                errorMessage = null,
                saveSuccessMessage = null
            )
        }
    }

    fun cancelEditing() {
        val current = _uiState.value.student
        _uiState.update {
            it.copy(
                isEditing = false,
                draft = current?.toDraft() ?: StudentEditDraft(),
                errorMessage = null
            )
        }
    }

    fun updateDraft(transform: (StudentEditDraft) -> StudentEditDraft) {
        _uiState.update { it.copy(draft = transform(it.draft), errorMessage = null) }
    }

    fun saveChanges() {
        if (_uiState.value.isSaving) return
        if (!permissions.canEditStudents) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can edit student records.")
            }
            return
        }
        val d = _uiState.value.draft
        val current = _uiState.value.student
        val trimmedName = d.fullName.trim()
        val trimmedPhone = d.phone.trim()
        val trimmedDob = d.dateOfBirth.trim()
        val trimmedBelt = d.belt.trim()
        val trimmedGender = JsonParsers.normalizeGenderForApi(d.gender)
        val trimmedEmergencyContact = d.emergencyContact.trim()
        val trimmedEmergencyPhone = d.emergencyPhone.trim()
        val trimmedNotes = d.notes.trim()
        val statusChanged = current != null && d.status != current.status
        when {
            trimmedName.length !in 2..100 -> {
                _uiState.update { it.copy(errorMessage = "Student name must be 2–100 characters.") }
                return
            }
            trimmedPhone.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Phone number cannot be empty.") }
                return
            }
            trimmedDob.isNotBlank() && !isValidProfileIsoDate(trimmedDob) -> {
                _uiState.update { it.copy(errorMessage = "Enter a valid date of birth (YYYY-MM-DD).") }
                return
            }
            statusChanged && !permissions.canToggleStudentStatus -> {
                _uiState.update {
                    it.copy(errorMessage = "Access denied. Only ADMIN accounts can change student membership status.")
                }
                return
            }
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            val previousOrDraftBase = (current ?: Student(studentId = studentId, fullName = trimmedName, phone = trimmedPhone)).copy(
                fullName = trimmedName,
                phone = trimmedPhone,
                dateOfBirth = trimmedDob,
                gender = trimmedGender,
                belt = trimmedBelt,
                emergencyContact = trimmedEmergencyContact,
                emergencyPhone = trimmedEmergencyPhone,
                notes = trimmedNotes
            )
            val result = repository.updateStudent(
                studentId = studentId,
                request = UpdateStudentRequest(
                    fullName = trimmedName,
                    phone = trimmedPhone,
                    dateOfBirth = trimmedDob,
                    gender = trimmedGender,
                    belt = trimmedBelt,
                    status = current?.status ?: d.status,
                    emergencyContact = trimmedEmergencyContact,
                    emergencyPhone = trimmedEmergencyPhone,
                    notes = trimmedNotes
                )
            )
            when (result) {
                is ApiResult.Success -> {
                    var updatedStudent = mergePatchedStudent(previousOrDraftBase, result.data).let { merged ->
                        if (result.data.studentId.isBlank() && result.data.fullName == "Unnamed Student") {
                            previousOrDraftBase
                        } else {
                            merged
                        }
                    }

                    if (statusChanged && permissions.canToggleStudentStatus) {
                        when (val statusRes = repository.updateStudentStatus(studentId = studentId, status = d.status)) {
                            is ApiResult.Success -> {
                                updatedStudent = updatedStudent.copy(
                                    status = d.status,
                                    updatedAt = statusRes.data.updatedAt.ifBlank { updatedStudent.updatedAt }
                                )
                                _uiState.update {
                                    it.copy(
                                        isSaving = false,
                                        isEditing = false,
                                        student = updatedStudent,
                                        draft = updatedStudent.toDraft(),
                                        errorMessage = null,
                                        saveSuccessMessage = "Student profile updated and marked as ${d.status.label}."
                                    )
                                }
                            }
                            is ApiResult.Error -> {
                                _uiState.update {
                                    it.copy(
                                        isSaving = false,
                                        isEditing = false,
                                        student = updatedStudent,
                                        draft = updatedStudent.toDraft(),
                                        errorMessage = "Details saved, but status update failed: ${statusRes.message}",
                                        saveSuccessMessage = null
                                    )
                                }
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                isEditing = false,
                                student = updatedStudent,
                                draft = updatedStudent.toDraft(),
                                errorMessage = null,
                                saveSuccessMessage = "Student profile updated successfully."
                            )
                        }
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

    fun toggleStudentStatus(targetStatus: StudentStatus) {
        if (_uiState.value.isTogglingStatus || _uiState.value.isSaving) return
        if (!permissions.canToggleStudentStatus) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can change student membership status.")
            }
            return
        }
        val current = _uiState.value.student ?: return
        if (current.status == targetStatus) return

        _uiState.update {
            it.copy(
                isTogglingStatus = true,
                errorMessage = null,
                saveSuccessMessage = null
            )
        }
        viewModelScope.launch {
            when (val result = repository.updateStudentStatus(studentId = studentId, status = targetStatus)) {
                is ApiResult.Success -> {
                    val hasRichStudentPayload = result.data.studentId.isNotBlank() ||
                        (result.data.fullName.isNotBlank() && result.data.fullName != "Unnamed Student")
                    val updated = if (hasRichStudentPayload) {
                        mergePatchedStudent(current, result.data).copy(status = targetStatus)
                    } else {
                        current.copy(
                            status = targetStatus,
                            updatedAt = result.data.updatedAt.ifBlank { current.updatedAt }
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isTogglingStatus = false,
                            student = updated,
                            draft = updated.toDraft(),
                            errorMessage = null,
                            saveSuccessMessage = "${updated.fullName} marked as ${updated.status.label}."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTogglingStatus = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun setPhotoError(message: String) {
        _uiState.update {
            it.copy(errorMessage = message, saveSuccessMessage = null)
        }
    }

    fun uploadPassportPhoto(fileBytes: ByteArray, fileName: String, mimeType: String) {
        if (_uiState.value.isUploadingPhoto) return
        if (!permissions.canEditStudents) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can set student passport photos.")
            }
            return
        }
        val current = _uiState.value.student ?: return
        _uiState.update {
            it.copy(isUploadingPhoto = true, errorMessage = null, saveSuccessMessage = null)
        }
        viewModelScope.launch {
            when (val res = repository.uploadStudentPhoto(current.studentId.ifBlank { studentId }, fileBytes, fileName, mimeType)) {
                is ApiResult.Success -> {
                    val updated = current.copy(
                        photoUrl = res.data,
                        photoSource = "admin"
                    )
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            student = updated,
                            errorMessage = null,
                            saveSuccessMessage = "Passport photo updated."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun removePassportPhoto() {
        if (_uiState.value.isUploadingPhoto) return
        if (!permissions.canEditStudents) {
            _uiState.update {
                it.copy(errorMessage = "Access denied. Only ADMIN accounts can remove student passport photos.")
            }
            return
        }
        val current = _uiState.value.student ?: return
        _uiState.update {
            it.copy(isUploadingPhoto = true, errorMessage = null, saveSuccessMessage = null)
        }
        viewModelScope.launch {
            when (val res = repository.removeStudentPhoto(current.studentId.ifBlank { studentId })) {
                is ApiResult.Success -> {
                    val updated = current.copy(photoUrl = "", photoSource = "")
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            student = updated,
                            errorMessage = null,
                            saveSuccessMessage = "Passport photo removed."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    private fun mergePatchedStudent(previous: Student?, patched: Student): Student {
        if (previous == null) return patched
        return patched.copy(
            studentId = patched.studentId.ifBlank { previous.studentId },
            fullName = if (patched.fullName == "Unnamed Student" && previous.fullName.isNotBlank()) {
                previous.fullName
            } else {
                patched.fullName
            },
            phone = patched.phone.ifBlank { previous.phone },
            dateOfBirth = patched.dateOfBirth.ifBlank { previous.dateOfBirth },
            gender = patched.gender.ifBlank { previous.gender },
            belt = patched.belt.ifBlank { previous.belt },
            emergencyContact = patched.emergencyContact.ifBlank { previous.emergencyContact },
            emergencyPhone = patched.emergencyPhone.ifBlank { previous.emergencyPhone },
            notes = patched.notes.ifBlank { previous.notes },
            registrationDate = patched.registrationDate.ifBlank { previous.registrationDate },
            telegramLinked = patched.telegramLinked || previous.telegramLinked,
            telegramUsername = patched.telegramUsername.ifBlank { previous.telegramUsername },
            telegramChatId = patched.telegramChatId.ifBlank { previous.telegramChatId },
            updatedAt = patched.updatedAt.ifBlank { previous.updatedAt },
            email = patched.email.ifBlank { previous.email },
            trainingGroup = patched.trainingGroup.ifBlank { previous.trainingGroup },
            photoUrl = patched.photoUrl.ifBlank { previous.photoUrl },
            photoSource = patched.photoSource.ifBlank { previous.photoSource }
        )
    }

    private fun Student.toDraft() = StudentEditDraft(
        fullName = fullName,
        phone = phone,
        dateOfBirth = dateOfBirth,
        gender = JsonParsers.normalizeGenderForApi(gender.ifBlank { "MALE" }),
        belt = belt.ifBlank { "White Belt" },
        trainingGroup = trainingGroup,
        status = status,
        emergencyContact = emergencyContact,
        emergencyPhone = emergencyPhone,
        notes = notes
    )

    class Factory(
        private val studentId: String,
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentProfileViewModel(studentId, repository, permissions) as T
        }
    }
}

package com.example.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.ApiResult
import com.example.core.network.StudentSelfRegistrationRequest
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistrationFieldErrors(
    val firstName: String? = null,
    val fatherName: String? = null,
    val grandfatherName: String? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val phone: String? = null,
    val emergencyContact: String? = null,
    val emergencyRelationship: String? = null,
    val emergencyPhone: String? = null,
    val guardianName: String? = null,
    val guardianPhone: String? = null,
    val guardianConsent: String? = null,
    val weightKg: String? = null,
    val consentTerms: String? = null,
    val pin: String? = null,
    val confirmPin: String? = null
) {
    fun hasAny(): Boolean = listOf(
        firstName, fatherName, grandfatherName, dateOfBirth, gender,
        phone, emergencyContact, emergencyRelationship, emergencyPhone,
        guardianName, guardianPhone, guardianConsent, weightKg, consentTerms, pin, confirmPin
    ).any { !it.isNullOrBlank() }

    fun firstErrorMessage(): String? = listOf(
        firstName, fatherName, grandfatherName, dateOfBirth, gender,
        phone, emergencyContact, emergencyRelationship, emergencyPhone,
        guardianName, guardianPhone, guardianConsent, weightKg, consentTerms, pin, confirmPin
    ).firstOrNull { !it.isNullOrBlank() }
}

data class StudentSelfRegisterUiState(
    val currentStep: Int = 1,
    val returnToReview: Boolean = false,
    val photoUri: String = "",
    val firstName: String = "",
    val fatherName: String = "",
    val grandfatherName: String = "",
    val dateOfBirth: String = "",
    val useEthiopianCalendar: Boolean = false,
    val gender: String = "", // NOTHING preselected
    val phoneDigits: String = "", // Normalized 9 local digits (starts with 9 or 7)
    val address: String = "",
    val emergencyContact: String = "",
    val emergencyRelationship: String = "",
    val emergencyPhoneDigits: String = "",
    val guardianName: String = "",
    val guardianPhoneDigits: String = "",
    val guardianConsent: Boolean = false,
    val healthNotes: String = "",
    val weightKgInput: String = "",
    val hasPriorTraining: Boolean = false,
    val priorStyle: String = "",
    val priorBelt: String = "",
    val consentTerms: Boolean = false,
    val pin: String = "",
    val confirmPin: String = "",
    val hasLoadedDraft: Boolean = false,
    val fieldErrors: RegistrationFieldErrors = RegistrationFieldErrors(),
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val applicationReference: String = ""
) {
    val fullName: String
        get() = listOf(firstName.trim(), fatherName.trim(), grandfatherName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")

    val computedAge: Int?
        get() = SelfRegistrationValidation.computeAgeYears(dateOfBirth)

    val isMinor: Boolean
        get() = (computedAge ?: 99) < 18

    val hasAnyInput: Boolean
        get() = firstName.isNotBlank() ||
            fatherName.isNotBlank() ||
            grandfatherName.isNotBlank() ||
            dateOfBirth.isNotBlank() ||
            gender.isNotBlank() ||
            phoneDigits.isNotBlank() ||
            address.isNotBlank() ||
            emergencyContact.isNotBlank() ||
            emergencyPhoneDigits.isNotBlank() ||
            guardianName.isNotBlank() ||
            photoUri.isNotBlank()
}

class StudentSelfRegisterViewModel(
    private val repository: AcademyRepository,
    initialDraftStore: RegistrationDraftStore? = null
) : ViewModel() {

    private var draftStore: RegistrationDraftStore? = initialDraftStore
    private val _uiState = MutableStateFlow(StudentSelfRegisterUiState())
    val uiState: StateFlow<StudentSelfRegisterUiState> = _uiState.asStateFlow()

    init {
        initialDraftStore?.load()?.let { draft ->
            _uiState.value = draft
        }
    }

    fun attachDraftStore(store: RegistrationDraftStore) {
        if (draftStore != null) return
        draftStore = store
        if (!_uiState.value.hasLoadedDraft && !_uiState.value.hasAnyInput) {
            store.load()?.let { draft ->
                _uiState.value = draft
            }
        }
    }

    fun persistDraft() {
        val current = _uiState.value
        if (current.successMessage == null && current.hasAnyInput) {
            runCatching { draftStore?.save(current) }
        }
    }

    fun discardDraft() {
        runCatching { draftStore?.clear() }
        _uiState.value = StudentSelfRegisterUiState(hasLoadedDraft = true)
    }

    fun onPhotoSelected(uri: String) = _uiState.update { it.copy(photoUri = uri) }
    fun onFirstNameChange(v: String) = _uiState.update {
        it.copy(
            firstName = SelfRegistrationValidation.capitalizeWords(v.take(40)),
            fieldErrors = it.fieldErrors.copy(firstName = null),
            errorMessage = null
        )
    }
    fun onFatherNameChange(v: String) = _uiState.update {
        it.copy(
            fatherName = SelfRegistrationValidation.capitalizeWords(v.take(40)),
            fieldErrors = it.fieldErrors.copy(fatherName = null),
            errorMessage = null
        )
    }
    fun onGrandfatherNameChange(v: String) = _uiState.update {
        it.copy(
            grandfatherName = SelfRegistrationValidation.capitalizeWords(v.take(40)),
            fieldErrors = it.fieldErrors.copy(grandfatherName = null),
            errorMessage = null
        )
    }
    fun onDateOfBirthChange(iso: String) = _uiState.update {
        it.copy(
            dateOfBirth = iso.trim(),
            fieldErrors = it.fieldErrors.copy(dateOfBirth = null),
            errorMessage = null
        )
    }
    fun onToggleEthiopianCalendar(enabled: Boolean) = _uiState.update {
        it.copy(useEthiopianCalendar = enabled)
    }
    fun onGenderChange(code: String) = _uiState.update {
        it.copy(
            gender = code,
            fieldErrors = it.fieldErrors.copy(gender = null),
            errorMessage = null
        )
    }
    fun onPhoneDigitsChange(digits: String) = _uiState.update {
        it.copy(
            phoneDigits = SelfRegistrationValidation.normalizeEthiopianLocalDigits(digits),
            fieldErrors = it.fieldErrors.copy(phone = null),
            errorMessage = null
        )
    }
    fun onAddressChange(v: String) = _uiState.update { it.copy(address = v.take(120), errorMessage = null) }
    fun onEmergencyContactChange(v: String) = _uiState.update {
        it.copy(
            emergencyContact = SelfRegistrationValidation.capitalizeWords(v.take(60)),
            fieldErrors = it.fieldErrors.copy(emergencyContact = null),
            errorMessage = null
        )
    }
    fun onEmergencyRelationshipChange(v: String) = _uiState.update {
        it.copy(
            emergencyRelationship = v,
            fieldErrors = it.fieldErrors.copy(emergencyRelationship = null),
            errorMessage = null
        )
    }
    fun onEmergencyPhoneDigitsChange(digits: String) = _uiState.update {
        it.copy(
            emergencyPhoneDigits = SelfRegistrationValidation.normalizeEthiopianLocalDigits(digits),
            fieldErrors = it.fieldErrors.copy(emergencyPhone = null),
            errorMessage = null
        )
    }
    fun onGuardianNameChange(v: String) = _uiState.update {
        it.copy(
            guardianName = SelfRegistrationValidation.capitalizeWords(v.take(60)),
            fieldErrors = it.fieldErrors.copy(guardianName = null),
            errorMessage = null
        )
    }
    fun onGuardianPhoneDigitsChange(digits: String) = _uiState.update {
        it.copy(
            guardianPhoneDigits = SelfRegistrationValidation.normalizeEthiopianLocalDigits(digits),
            fieldErrors = it.fieldErrors.copy(guardianPhone = null),
            errorMessage = null
        )
    }
    fun onGuardianConsentChange(checked: Boolean) = _uiState.update {
        it.copy(
            guardianConsent = checked,
            fieldErrors = it.fieldErrors.copy(guardianConsent = null),
            errorMessage = null
        )
    }
    fun onHealthNotesChange(v: String) = _uiState.update { it.copy(healthNotes = v.take(300), errorMessage = null) }
    fun onWeightKgChange(v: String) = _uiState.update {
        val cleaned = v.filter { c -> c.isDigit() || c == '.' }.take(6)
        it.copy(
            weightKgInput = cleaned,
            fieldErrors = it.fieldErrors.copy(weightKg = null),
            errorMessage = null
        )
    }
    fun onHasPriorTrainingChange(hasPrior: Boolean) = _uiState.update {
        it.copy(
            hasPriorTraining = hasPrior,
            priorStyle = if (hasPrior) it.priorStyle else "",
            priorBelt = if (hasPrior) it.priorBelt else ""
        )
    }
    fun onPriorStyleChange(v: String) = _uiState.update { it.copy(priorStyle = v.take(50)) }
    fun onPriorBeltChange(v: String) = _uiState.update { it.copy(priorBelt = v) }
    fun onConsentTermsChange(checked: Boolean) = _uiState.update {
        it.copy(consentTerms = checked, fieldErrors = it.fieldErrors.copy(consentTerms = null), errorMessage = null)
    }
    // Never persist a PIN in the local registration draft.
    fun onPinChange(value: String) = _uiState.update { it.copy(pin = value.filter(Char::isDigit).take(8), fieldErrors = it.fieldErrors.copy(pin = null, confirmPin = null), errorMessage = null) }
    fun onConfirmPinChange(value: String) = _uiState.update { it.copy(confirmPin = value.filter(Char::isDigit).take(8), fieldErrors = it.fieldErrors.copy(confirmPin = null), errorMessage = null) }

    fun validateStep1Blur(field: String, copy: RegistrationCopy) {
        val s = _uiState.value
        val updated = when (field) {
            "firstName" -> s.fieldErrors.copy(firstName = if (s.firstName.trim().length < 2) copy.errFirstName else null)
            "fatherName" -> s.fieldErrors.copy(fatherName = if (s.fatherName.trim().length < 2) copy.errFatherName else null)
            "grandfatherName" -> s.fieldErrors.copy(grandfatherName = if (s.grandfatherName.trim().length < 2) copy.errGrandfatherName else null)
            else -> s.fieldErrors
        }
        _uiState.update { it.copy(fieldErrors = updated) }
    }

    fun validatePhoneBlur(copy: RegistrationCopy) {
        val s = _uiState.value
        val err = if (!SelfRegistrationValidation.isValidEthiopianLocalPhone(s.phoneDigits)) copy.errPhoneInvalid else null
        _uiState.update { it.copy(fieldErrors = it.fieldErrors.copy(phone = err)) }
    }

    fun validateStep(step: Int, copy: RegistrationCopy): RegistrationFieldErrors {
        val s = _uiState.value
        return when (step) {
            1 -> {
                val dobErr = when {
                    s.dateOfBirth.isBlank() -> copy.errDobRequired
                    SelfRegistrationValidation.isFutureIsoDate(s.dateOfBirth) -> copy.errDobFuture
                    SelfRegistrationValidation.computeAgeYears(s.dateOfBirth) == null -> copy.errDobInvalid
                    else -> null
                }
                RegistrationFieldErrors(
                    firstName = if (s.firstName.trim().length < 2) copy.errFirstName else null,
                    fatherName = if (s.fatherName.trim().length < 2) copy.errFatherName else null,
                    grandfatherName = if (s.grandfatherName.trim().length < 2) copy.errGrandfatherName else null,
                    dateOfBirth = dobErr,
                    gender = if (s.gender.isBlank()) copy.errGenderRequired else null
                )
            }
            2 -> RegistrationFieldErrors(
                phone = if (!SelfRegistrationValidation.isValidEthiopianLocalPhone(s.phoneDigits)) copy.errPhoneInvalid else null
            )
            3 -> {
                val emPhoneErr = when {
                    !SelfRegistrationValidation.isValidEthiopianLocalPhone(s.emergencyPhoneDigits) -> copy.errPhoneInvalid
                    s.emergencyPhoneDigits == s.phoneDigits && s.phoneDigits.isNotBlank() -> copy.errEmergencyPhoneSame
                    else -> null
                }
                val isMinor = s.isMinor
                RegistrationFieldErrors(
                    emergencyContact = if (s.emergencyContact.trim().length < 2) copy.errEmergencyName else null,
                    emergencyRelationship = if (s.emergencyRelationship.isBlank()) copy.errEmergencyRelationship else null,
                    emergencyPhone = emPhoneErr,
                    guardianName = if (isMinor && s.guardianName.trim().length < 2) copy.errGuardianName else null,
                    guardianPhone = if (isMinor && !SelfRegistrationValidation.isValidEthiopianLocalPhone(s.guardianPhoneDigits)) copy.errGuardianPhone else null,
                    guardianConsent = if (isMinor && !s.guardianConsent) copy.errGuardianConsent else null,
                    weightKg = if (!SelfRegistrationValidation.isValidWeightKg(s.weightKgInput)) copy.errWeightRange else null
                )
            }
            else -> RegistrationFieldErrors(
                consentTerms = if (!s.consentTerms) copy.errConsentRequired else null,
                guardianConsent = if (s.isMinor && !s.guardianConsent) copy.errGuardianConsent else null,
                pin = if (s.pin.length !in 5..8) copy.errPinLength else null,
                confirmPin = when { s.confirmPin.length !in 5..8 -> copy.errPinLength; s.confirmPin != s.pin -> copy.errPinMismatch; else -> null }
            )
        }
    }

    /** Returns true if navigation advanced, false if validation errors surfaced. */
    fun onContinue(copy: RegistrationCopy): Boolean {
        val s = _uiState.value
        val errors = validateStep(s.currentStep, copy)
        if (errors.hasAny()) {
            _uiState.update { it.copy(fieldErrors = errors, errorMessage = null) }
            return false
        }
        val nextStep = if (s.returnToReview) 4 else (s.currentStep + 1).coerceAtMost(4)
        _uiState.update {
            it.copy(
                currentStep = nextStep,
                returnToReview = false,
                fieldErrors = RegistrationFieldErrors(),
                errorMessage = null
            )
        }
        persistDraft()
        return true
    }

    fun goBackStep(): Boolean {
        val s = _uiState.value
        if (s.currentStep <= 1) return false
        _uiState.update {
            it.copy(
                currentStep = (it.currentStep - 1).coerceAtLeast(1),
                returnToReview = false,
                fieldErrors = RegistrationFieldErrors(),
                errorMessage = null
            )
        }
        return true
    }

    fun jumpToStepFromReview(step: Int) {
        _uiState.update {
            it.copy(
                currentStep = step.coerceIn(1, 3),
                returnToReview = true,
                fieldErrors = RegistrationFieldErrors(),
                errorMessage = null
            )
        }
    }

    fun submit(copy: RegistrationCopy) {
        val s = _uiState.value
        if (s.isSubmitting) return

        val reviewErr = validateStep(4, copy)
        if (reviewErr.hasAny()) {
            _uiState.update { it.copy(fieldErrors = reviewErr, errorMessage = reviewErr.firstErrorMessage()) }
            return
        }

        val fullName = s.fullName
        val e164Phone = SelfRegistrationValidation.toE164(s.phoneDigits)
        val e164EmergencyPhone = SelfRegistrationValidation.toE164(s.emergencyPhoneDigits)
        val weight = s.weightKgInput.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()

        // Preserve exact backend API contract by packing optional profile metadata into notes.
        val combinedNotes = buildList {
            if (s.address.isNotBlank()) add("Address: ${s.address.trim()}")
            if (s.emergencyRelationship.isNotBlank()) add("Emergency Relationship: ${s.emergencyRelationship}")
            if (s.isMinor && (s.guardianName.isNotBlank() || s.guardianPhoneDigits.isNotBlank())) {
                val gPhone = SelfRegistrationValidation.toE164(s.guardianPhoneDigits)
                add("Guardian: ${s.guardianName.trim()} • $gPhone (consent confirmed)")
            }
            if (s.hasPriorTraining) {
                val details = listOfNotNull(
                    s.priorStyle.trim().takeIf { it.isNotBlank() },
                    s.priorBelt.trim().takeIf { it.isNotBlank() }?.let { "Last belt: $it" }
                ).joinToString(" • ").ifBlank { "Yes" }
                add("Prior Experience: $details")
            }
            if (s.healthNotes.isNotBlank()) add("Health Notes: ${s.healthNotes.trim()}")
        }.joinToString("\n")

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val res = repository.submitStudentApplication(
                StudentSelfRegistrationRequest(
                    fullName = fullName,
                    phone = e164Phone,
                    dateOfBirth = s.dateOfBirth.trim(),
                    gender = s.gender,
                    weightKg = weight,
                    emergencyContact = s.emergencyContact.trim(),
                    emergencyPhone = e164EmergencyPhone,
                    password = s.pin,
                    preferredGroup = if (s.isMinor) "Youth" else "",
                    notes = combinedNotes
                )
            )
            when (res) {
                is ApiResult.Success -> {
                    runCatching { draftStore?.clear() }
                    val refId = res.data.id.takeIf { it.isNotBlank() } ?: "PENDING"
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            applicationReference = refId,
                            successMessage = "Application submitted for ${res.data.fullName}."
                        )
                    }
                }
                is ApiResult.Error -> {
                    val lower = res.message.lowercase()
                    when {
                        res.statusCode == 409 || "already registered" in lower || "duplicate" in lower -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    currentStep = 2,
                                    fieldErrors = it.fieldErrors.copy(phone = copy.errPhoneExists),
                                    errorMessage = copy.errPhoneExists
                                )
                            }
                        }
                        res.statusCode in listOf(404, 405, 501) -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    errorMessage = "Online application is not yet enabled on the live server. Please register at the Dojang Desk or via @BirukTaekwondoAcademyBot."
                                )
                            }
                        }
                        else -> {
                            _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                        }
                    }
                }
            }
        }
    }

    class Factory(private val repository: AcademyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = StudentSelfRegisterViewModel(repository) as T
    }
}

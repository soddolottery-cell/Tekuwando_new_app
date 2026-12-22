package com.example.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.network.ApiResult
import com.example.core.network.StudentSelfRegistrationRequest
import com.example.data.AcademyRepository
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyFormTextField
import com.example.ui.components.AcademySectionHeader
import com.example.ui.theme.AcademyError
import com.example.ui.theme.AcademyGoldPrimary
import com.example.ui.theme.AcademyGoldSecondary
import com.example.ui.theme.AcademyNavyPrimary
import com.example.ui.theme.AcademyNavySecondary
import com.example.ui.theme.AcademySuccess
import com.example.ui.theme.AcademyTextPrimary
import com.example.ui.theme.AcademyTextSecondary
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudentSelfRegisterUiState(
    val fullName: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: String = "MALE",
    val address: String = "",
    val weightKgInput: String = "",
    val emergencyContact: String = "",
    val emergencyPhone: String = "",
    val guardianName: String = "",
    val guardianPhone: String = "",
    val previousExperience: String = "",
    val preferredGroup: String = "",
    val notes: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class StudentSelfRegisterViewModel(
    private val repository: AcademyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentSelfRegisterUiState())
    val uiState: StateFlow<StudentSelfRegisterUiState> = _uiState.asStateFlow()

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, errorMessage = null, successMessage = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phone = v, errorMessage = null, successMessage = null) }
    fun onDateOfBirthChange(v: String) = _uiState.update { it.copy(dateOfBirth = v, errorMessage = null, successMessage = null) }
    fun onGenderChange(v: String) = _uiState.update { it.copy(gender = v, errorMessage = null, successMessage = null) }
    fun onAddressChange(v: String) = _uiState.update { it.copy(address = v, errorMessage = null, successMessage = null) }
    fun onWeightKgChange(v: String) = _uiState.update { it.copy(weightKgInput = v, errorMessage = null, successMessage = null) }
    fun onEmergencyContactChange(v: String) = _uiState.update { it.copy(emergencyContact = v, errorMessage = null, successMessage = null) }
    fun onEmergencyPhoneChange(v: String) = _uiState.update { it.copy(emergencyPhone = v, errorMessage = null, successMessage = null) }
    fun onGuardianNameChange(v: String) = _uiState.update { it.copy(guardianName = v, errorMessage = null, successMessage = null) }
    fun onGuardianPhoneChange(v: String) = _uiState.update { it.copy(guardianPhone = v, errorMessage = null, successMessage = null) }
    fun onPreviousExperienceChange(v: String) = _uiState.update { it.copy(previousExperience = v, errorMessage = null, successMessage = null) }
    fun onPreferredGroupChange(v: String) = _uiState.update { it.copy(preferredGroup = v, errorMessage = null, successMessage = null) }
    fun onNotesChange(v: String) = _uiState.update { it.copy(notes = v, errorMessage = null, successMessage = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v.take(8), errorMessage = null, successMessage = null) }
    fun onConfirmPasswordChange(v: String) = _uiState.update { it.copy(confirmPassword = v.take(8), errorMessage = null, successMessage = null) }

    fun submit() {
        val s = _uiState.value
        if (s.isSubmitting) return

        val name = s.fullName.trim()
        val phone = s.phone.trim()
        val dob = s.dateOfBirth.trim()
        val emName = s.emergencyContact.trim()
        val emPhone = s.emergencyPhone.trim()
        val password = s.password
        val confirmPassword = s.confirmPassword
        val weight = s.weightKgInput.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            val parsed = raw.toDoubleOrNull()
            if (parsed == null || parsed <= 5.0 || parsed > 250.0) {
                _uiState.update { it.copy(errorMessage = "Weight (kg) must be a valid number between 6 and 250.") }
                return
            }
            parsed
        }

        when {
            name.length < 3 -> {
                _uiState.update { it.copy(errorMessage = "Please enter the student's full name.") }
                return
            }
            phone.length < 9 -> {
                _uiState.update { it.copy(errorMessage = "Please enter a valid Ethiopian phone number.") }
                return
            }
            !Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dob) -> {
                _uiState.update { it.copy(errorMessage = "Birth date must use YYYY-MM-DD format (e.g. 2010-05-14).") }
                return
            }
            emName.isBlank() || emPhone.length < 9 -> {
                _uiState.update { it.copy(errorMessage = "Emergency contact name and phone number are required.") }
                return
            }
            password.length !in 5..8 -> {
                _uiState.update { it.copy(errorMessage = "Password must be 5–8 characters.") }
                return
            }
            password != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "Passwords do not match. Please confirm your password.") }
                return
            }
        }

        // Preserve existing backend API contract by appending optional profile metadata into notes.
        val combinedNotes = buildList {
            if (s.address.isNotBlank()) add("Address: ${s.address.trim()}")
            if (s.guardianName.isNotBlank() || s.guardianPhone.isNotBlank()) {
                val gInfo = listOf(s.guardianName.trim(), s.guardianPhone.trim()).filter { it.isNotBlank() }.joinToString(" • ")
                add("Guardian: $gInfo")
            }
            if (s.previousExperience.isNotBlank()) add("Prior Experience: ${s.previousExperience.trim()}")
            if (s.notes.isNotBlank()) add(s.notes.trim())
        }.joinToString("\n")

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val res = repository.submitStudentApplication(
                StudentSelfRegistrationRequest(
                    fullName = name,
                    phone = phone,
                    dateOfBirth = dob,
                    gender = s.gender,
                    weightKg = weight,
                    emergencyContact = emName,
                    emergencyPhone = emPhone,
                    preferredGroup = s.preferredGroup,
                    notes = combinedNotes,
                    password = password
                )
            )
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Application submitted for ${res.data.fullName}. After administrator approval, your permanent 5-digit Student ID will be issued and your chosen password will become active."
                        )
                    }
                }
                is ApiResult.Error -> {
                    val friendly = if (res.statusCode in listOf(404, 405, 501)) {
                        "Online application endpoint is not yet enabled on the live server. Please complete registration through the Academy Registration Office or official Telegram bot."
                    } else {
                        res.message
                    }
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = friendly) }
                }
            }
        }
    }

    class Factory(private val repository: AcademyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = StudentSelfRegisterViewModel(repository) as T
    }
}

@Composable
fun StudentSelfRegisterScreen(
    viewModel: StudentSelfRegisterViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val lang = LocalAcademyLanguage.current
    val focusManager = LocalFocusManager.current

    fun tr(en: String, am: String, om: String): String = when (lang) {
        AcademyLanguage.AM -> am
        AcademyLanguage.OM -> om
        AcademyLanguage.EN -> en
    }

    val cardBg = if (colors.isDark) AcademyNavySecondary else PureWhite

    Scaffold(
        containerColor = if (colors.isDark) AcademyNavyPrimary else colors.pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AcademyNavyPrimary)
                    .statusBarsPadding()
            ) {
                AcademyCompactHeader(
                    eyebrow = tr("NEW APPLICATION", "አዲስ ማመልከቻ", "GALMEE HAARAA"),
                    title = tr("Student Registration", "አዲስ ተማሪ ምዝገባ", "Galmee Barataa"),
                    subtitle = tr(
                        "Submit application for academy approval",
                        "ለአካዳሚ ይሁንታ ማመልከቻ ያስገቡ",
                        "Mirkaneessa akkaadaamiitiif galmaa'aa"
                    ),
                    onBack = onBack,
                    backTestTag = "self_register_back_button"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Subtle calm info strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (colors.isDark) AcademyNavySecondary else AcademyNavyPrimary
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AcademyGoldPrimary.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = AcademyGoldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = tr(
                            "Upon administrator approval, a permanent 5-digit Student ID is issued. Student IDs are permanent and never reused.",
                            "ማመልከቻዎ በአስተዳዳሪ ከተረጋገጠ በኋላ የማይቀየር ባለ 5 አሃዝ የተማሪ መታወቂያ ይሰጥዎታል።",
                            "Mirkaneessa bulchaa booda Eenyummaan Barataa dijiitii 5 dhaabbataan ni kennama."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AcademyTextPrimary
                    )
                }
            }

            AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("self_register_error_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (colors.isDark) AcademyError.copy(alpha = 0.14f) else colors.errorBg
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (colors.isDark) AcademyError else colors.errorFg
                        )
                        Text(
                            state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (colors.isDark) AcademyError else colors.errorFg
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !state.successMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("self_register_success_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (colors.isDark) AcademySuccess.copy(alpha = 0.14f) else colors.successBg
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (colors.isDark) AcademySuccess else colors.successFg
                            )
                            Text(
                                text = state.successMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (colors.isDark) AcademySuccess else colors.successFg
                            )
                        }
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (colors.isDark) AcademySuccess else colors.successFg).copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = tr("Back to Sign In", "ወደ መግቢያ ተመለስ", "Gara Seensaatti Deebi'i"),
                                color = if (colors.isDark) AcademySuccess else colors.successFg,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Section 1: Athlete Information
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AcademySectionHeader(
                        title = tr("Athlete Profile", "የአትሌት መረጃ", "Odeeffannoo Atileetii")
                    )

                    AcademyFormTextField(
                        value = state.fullName,
                        onValueChange = viewModel::onFullNameChange,
                        label = tr("Full Name *", "ሙሉ ስም *", "Maqaa Guutuu *"),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_fullname")
                    )

                    AcademyFormTextField(
                        value = state.phone,
                        onValueChange = viewModel::onPhoneChange,
                        label = tr("Phone Number *", "ስልክ ቁጥር *", "Lakkoofsa Bilbilaa *"),
                        placeholder = "+251 9...",
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_phone")
                    )

                    AcademyFormTextField(
                        value = state.dateOfBirth,
                        onValueChange = viewModel::onDateOfBirthChange,
                        label = tr("Date of Birth (YYYY-MM-DD) *", "የትውልድ ቀን (YYYY-MM-DD) *", "Guyyaa Dhalootaa (YYYY-MM-DD) *"),
                        placeholder = "2010-05-14",
                        leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_dob")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Gender:", "ጾታ:", "Saala:"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        listOf(
                            "MALE" to tr("Male", "ወንድ", "Dhiira"),
                            "FEMALE" to tr("Female", "ሴት", "Dubartii")
                        ).forEach { (code, label) ->
                            val selected = state.gender == code
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onGenderChange(code) },
                                label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AcademyGoldPrimary,
                                    selectedLabelColor = AcademyNavyPrimary,
                                    containerColor = colors.surfaceSubtle,
                                    labelColor = colors.textPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.divider,
                                    selectedBorderColor = AcademyGoldPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("self_reg_gender_${code.lowercase()}")
                            )
                        }
                    }

                    AcademyFormTextField(
                        value = state.address,
                        onValueChange = viewModel::onAddressChange,
                        label = tr("Residential Address (Optional)", "መኖሪያ አድራሻ (አማራጭ)", "Teessoo Manaa (Filannoo)"),
                        placeholder = tr("Sub-city, Woreda / Area", "ክፍለ ከተማ / ሰፈር", "Kutaa Magaalaa / Naannoo"),
                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_address")
                    )

                    AcademyFormTextField(
                        value = state.weightKgInput,
                        onValueChange = viewModel::onWeightKgChange,
                        label = tr("Weight in kg (Optional)", "ክብደት በኪ.ግ (አማራጭ)", "Ulfaatina kg (Filannoo)"),
                        placeholder = "e.g. 54.5",
                        leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_weight")
                    )
                }
            }

            // Section 2: Emergency & Guardian Contact
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AcademySectionHeader(
                        title = tr("Emergency & Guardian", "የአደጋ ጊዜ ተጠሪ እና ወላጅ", "Qunnamtii Balaa fi Maatii")
                    )

                    AcademyFormTextField(
                        value = state.emergencyContact,
                        onValueChange = viewModel::onEmergencyContactChange,
                        label = tr("Emergency Contact Name *", "የአደጋ ጊዜ ተጠሪ ስም *", "Maqaa Qunnamtii Balaa *"),
                        leadingIcon = { Icon(Icons.Default.ContactPhone, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_emergency_contact")
                    )

                    AcademyFormTextField(
                        value = state.emergencyPhone,
                        onValueChange = viewModel::onEmergencyPhoneChange,
                        label = tr("Emergency Contact Phone *", "የአደጋ ጊዜ ተጠሪ ስልክ *", "Bilbila Qunnamtii Balaa *"),
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_emergency_phone")
                    )

                    HorizontalDivider(color = colors.divider.copy(alpha = 0.7f))

                    AcademyFormTextField(
                        value = state.guardianName,
                        onValueChange = viewModel::onGuardianNameChange,
                        label = tr("Parent / Guardian Name (If Minor)", "የወላጅ / አሳዳጊ ስም (አማራጭ)", "Maqaa Maatii / Guddistuu (Filannoo)"),
                        leadingIcon = { Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_guardian_name")
                    )

                    AcademyFormTextField(
                        value = state.guardianPhone,
                        onValueChange = viewModel::onGuardianPhoneChange,
                        label = tr("Guardian Phone (Optional)", "የወላጅ ስልክ ቁጥር (አማራጭ)", "Bilbila Maatii (Filannoo)"),
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_guardian_phone")
                    )
                }
            }

            // Section 3: Experience & Training Preferences + Submit
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                shadowElevation = if (colors.isDark) 0.dp else 1.5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AcademySectionHeader(
                        title = tr("Experience & Preferences", "ልምድ እና የስልጠና ምርጫ", "Muuxannoo fi Filannoo Leenjii")
                    )

                    AcademyFormTextField(
                        value = state.previousExperience,
                        onValueChange = viewModel::onPreviousExperienceChange,
                        label = tr("Previous Taekwondo Experience", "ቀደም ሲል የነበረ የቴኳንዶ ልምድ", "Muuxannoo Teekwaandoo Duraanii"),
                        placeholder = tr("Beginner / Former belt rank / Club", "ጀማሪ / የቀድሞ ቀበቶ", "Jalqabaa / Qabattoo duraa"),
                        leadingIcon = { Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_experience")
                    )

                    AcademyFormTextField(
                        value = state.preferredGroup,
                        onValueChange = viewModel::onPreferredGroupChange,
                        label = tr("Preferred Training Group (Optional)", "የስልጠና ቡድን (አማራጭ)", "Garee Leenjii Filatame (Filannoo)"),
                        placeholder = "Morning / Evening / Youth",
                        leadingIcon = { Icon(Icons.Default.Group, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_group")
                    )

                    AcademyFormTextField(
                        value = state.notes,
                        onValueChange = viewModel::onNotesChange,
                        label = tr("Additional / Medical Notes", "ተጨማሪ ወይም የጤና ማስታወሻ", "Yaadannoo Dabalataa / Fayyaa"),
                        leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = colors.iconTint) },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.testTag("self_reg_notes")
                    )

                    AcademyFormTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = tr("Create Password (5–8 characters) *", "የይለፍ ቃል ይፍጠሩ (5–8 ቁምፊ) *", "Jecha Darbii Uumi (5–8) *"),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("self_reg_password")
                    )

                    AcademyFormTextField(
                        value = state.confirmPassword,
                        onValueChange = viewModel::onConfirmPasswordChange,
                        label = tr("Confirm Password *", "የይለፍ ቃል ድጋሚ ያስገቡ *", "Jecha Darbii Mirkaneessi *"),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.testTag("self_reg_confirm_password")
                    )

                    Text(
                        text = tr(
                            "Your password is securely hashed by the academy server and will only work after your application is approved.",
                            "የይለፍ ቃልዎ በአካዳሚው ሰርቨር በደህና ይጠበቃል፤ ማመልከቻዎ ከጸደቀ በኋላ ብቻ ይሰራል።",
                            "Jecha darbii keessan nageenyaan kuufama; erga iyyannoon keessan ragga'ee booda qofa ni hojjeta."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (colors.isDark) AcademyTextSecondary else colors.textSecondary
                    )

                    Text(
                        text = tr(
                            "Fields marked * are required for academy review.",
                            "በ* ምልክት የተደረጉ መረጃዎች የግድ ያስፈልጋሉ።",
                            "Iddoowwan * qaban dirqama guutamuu qabu."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (colors.isDark) AcademyTextSecondary else colors.textSecondary
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.submit()
                        },
                        enabled = !state.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcademyGoldPrimary,
                            contentColor = AcademyNavyPrimary,
                            disabledContainerColor = AcademyGoldPrimary.copy(alpha = 0.65f),
                            disabledContentColor = AcademyNavyPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("self_reg_submit_button")
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                color = AcademyNavyPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = tr("Submit Registration Application", "ማመልከቻ ላክ", "Galmee Ergi"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AcademyNavyPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

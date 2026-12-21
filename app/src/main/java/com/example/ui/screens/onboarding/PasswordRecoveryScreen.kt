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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.network.ApiResult
import com.example.core.network.PasswordRecoveryRequest
import com.example.data.AcademyRepository
import com.example.ui.components.AcademyCompactHeader
import com.example.ui.components.AcademyFormTextField
import com.example.ui.components.AcademySectionHeader
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PasswordRecoveryUiState(
    val identifier: String = "",
    val contactPhone: String = "",
    val reason: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class PasswordRecoveryViewModel(
    private val repository: AcademyRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(PasswordRecoveryUiState())
    val uiState: StateFlow<PasswordRecoveryUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(v: String) = _uiState.update { it.copy(identifier = v, errorMessage = null, successMessage = null) }
    fun onContactPhoneChange(v: String) = _uiState.update { it.copy(contactPhone = v, errorMessage = null, successMessage = null) }
    fun onReasonChange(v: String) = _uiState.update { it.copy(reason = v, errorMessage = null, successMessage = null) }

    fun submit() {
        val s = _uiState.value
        if (s.isSubmitting) return
        val id = s.identifier.trim()
        if (id.length < 3) {
            _uiState.update { it.copy(errorMessage = "Enter your Student ID or Staff Email address.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (
                val res = repository.requestPasswordRecovery(
                    PasswordRecoveryRequest(
                        identifier = id,
                        contactPhone = s.contactPhone.trim(),
                        reason = s.reason.trim()
                    )
                )
            ) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSubmitting = false, successMessage = res.data.message)
                }
                is ApiResult.Error -> {
                    val msg = if (res.statusCode in listOf(404, 405, 501)) {
                        "Automated password reset is not enabled on the server yet. Please contact the Academy Administrator directly to verify your identity and reset your password."
                    } else {
                        res.message
                    }
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = msg) }
                }
            }
        }
    }

    class Factory(private val repository: AcademyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PasswordRecoveryViewModel(repository) as T
    }
}

@Composable
fun PasswordRecoveryScreen(
    viewModel: PasswordRecoveryViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AcademyTheme.colors
    val isAm = LocalAcademyLanguage.current == AcademyLanguage.AM
    val focusManager = LocalFocusManager.current

    Scaffold(
        containerColor = colors.pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavyDeep)
                    .statusBarsPadding()
            ) {
                AcademyCompactHeader(
                    eyebrow = if (isAm) "የመለያ እገዛ" else "ACCOUNT SUPPORT",
                    title = if (isAm) "የይለፍ ቃል ማስመለሻ" else "Password Recovery",
                    subtitle = if (isAm) "የመግቢያ እገዛ ይጠይቁ" else "Request credential reset assistance",
                    onBack = onBack,
                    backTestTag = "recovery_back_button"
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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(NavyElevated, NavyDeep)))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockReset,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (isAm) {
                            "የይለፍ ቃልዎን ከረሱ የተማሪ መታወቂያ ወይም ኢሜይል እና ስልክ ቁጥርዎን ያስገቡ።"
                        } else {
                            "Enter your Student ID or staff email plus your registered phone number to initiate account verification."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite
                    )
                }
            }

            AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .testTag("recovery_error_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorBg,
                    border = BorderStroke(1.dp, colors.errorFg.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.errorFg)
                        Text(state.errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.errorFg)
                    }
                }
            }

            AnimatedVisibility(visible = !state.successMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .testTag("recovery_success_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.successBg,
                    border = BorderStroke(1.dp, colors.successFg.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.successFg)
                        Text(state.successMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.successFg)
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 2.dp),
                border = BorderStroke(1.dp, colors.divider)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AcademySectionHeader(
                        title = if (isAm) "የመለያ ማረጋገጫ መረጃ" else "Account Verification Details"
                    )

                    AcademyFormTextField(
                        value = state.identifier,
                        onValueChange = viewModel::onIdentifierChange,
                        label = if (isAm) "የተማሪ መታወቂያ ወይም ኢሜይል" else "Student ID or Staff Email *",
                        placeholder = if (isAm) "መታወቂያ ወይም ኢሜይል" else "e.g. 100234 or name@academy.et",
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("recovery_identifier_input")
                    )

                    AcademyFormTextField(
                        value = state.contactPhone,
                        onValueChange = viewModel::onContactPhoneChange,
                        label = if (isAm) "የተመዘገበ ስልክ ቁጥር" else "Registered Phone Number",
                        placeholder = "+251 9...",
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.iconTint) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.testTag("recovery_phone_input")
                    )

                    AcademyFormTextField(
                        value = state.reason,
                        onValueChange = viewModel::onReasonChange,
                        label = if (isAm) "ማብራሪያ (አማራጭ)" else "Note for Academy Admin (Optional)",
                        leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = colors.iconTint) },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            viewModel.submit()
                        }),
                        modifier = Modifier.testTag("recovery_reason_input")
                    )

                    Text(
                        text = if (isAm) {
                            "ለደህንነት ሲባል የይለፍ ቃል ለውጥ በአስተዳደር ማረጋገጫ ብቻ ይከናወናል።"
                        } else {
                            "For athlete and academy security, credential resets require administrator verification."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.submit()
                        },
                        enabled = !state.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("recovery_submit_button")
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                color = GoldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isAm) "ጥያቄ ላክ" else "Submit Recovery Request",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

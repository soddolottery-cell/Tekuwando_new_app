package com.example.ui.screens.onboarding

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import com.example.core.network.rememberIsOnline
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.i18n.LocalAcademyLanguage
import com.example.ui.screens.student.AccountInfoSheetType
import com.example.ui.screens.student.AccountSupportModalSheet
import com.example.ui.screens.student.DojoProfileColors
import com.example.ui.screens.student.DojoProfileType
import com.example.ui.screens.student.rememberDojoProfileColors

private const val TELEGRAM_BOT_URL = "https://t.me/BirukTaekwondoAcademyBot"

@Composable
fun StudentSelfRegisterScreen(
    viewModel: StudentSelfRegisterViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = LocalAcademyLanguage.current
    val copy = remember(lang) { RegistrationCopy.of(lang) }
    val colors = rememberDojoProfileColors()
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(context) {
        viewModel.attachDraftStore(SharedPrefsRegistrationDraftStore(context))
    }

    // Announce step transitions for TalkBack
    LaunchedEffect(state.currentStep) {
        val stepName = copy.stepNames.getOrElse(state.currentStep - 1) { "" }
        view.announceForAccessibility(copy.stepSubtitle(state.currentStep, stepName))
    }

    val isOffline = !rememberIsOnline()

    var showExitDialog by remember { mutableStateOf(false) }
    var showPhotoSheet by remember { mutableStateOf(false) }
    var activeLegalSheet by remember { mutableStateOf<AccountInfoSheetType?>(null) }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onPhotoSelected(uri.toString())
        }
    }

    // Zero-permission Contact picker via ACTION_PICK (no READ_CONTACTS manifest permission needed)
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val contactUri = result.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0).orEmpty()
                    val num = cursor.getString(1).orEmpty()
                    if (name.isNotBlank() && state.emergencyContact.isBlank()) {
                        viewModel.onEmergencyContactChange(name)
                    }
                    if (num.isNotBlank()) {
                        viewModel.onEmergencyPhoneDigitsChange(num)
                    }
                }
            }
        }
    }

    val handleBack: () -> Unit = {
        if (state.successMessage != null) {
            onBack()
        } else if (viewModel.goBackStep()) {
            focusManager.clearFocus()
        } else if (state.hasAnyInput) {
            showExitDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(onBack = handleBack)

    if (showExitDialog) {
        ExitDraftDialog(
            copy = copy,
            colors = colors,
            onSaveDraft = {
                viewModel.persistDraft()
                showExitDialog = false
                onBack()
            },
            onDiscard = {
                viewModel.discardDraft()
                showExitDialog = false
                onBack()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    if (showPhotoSheet) {
        PhotoPickerSheet(
            hasPhoto = state.photoUri.isNotBlank(),
            copy = copy,
            colors = colors,
            onPickGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemove = { viewModel.onPhotoSelected("") },
            onDismiss = { showPhotoSheet = false }
        )
    }

    activeLegalSheet?.let { sheet ->
        AccountSupportModalSheet(sheetType = sheet, onDismiss = { activeLegalSheet = null })
    }

    if (state.successMessage != null) {
        Scaffold(containerColor = colors.background) { innerPadding ->
            RegistrationSuccessStatus(
                referenceId = state.applicationReference,
                copy = copy,
                colors = colors,
                onBackToSignIn = onBack,
                onContactAcademy = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_BOT_URL)))
                    }
                },
                modifier = Modifier
                    .padding(innerPadding)
                    .navigationBarsPadding()
            )
        }
        return
    }

    val currentStepName = copy.stepNames.getOrElse(state.currentStep - 1) { "" }
    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                RegistrationTopBar(
                    title = copy.topTitle,
                    subtitle = copy.stepSubtitle(state.currentStep, currentStepName),
                    colors = colors,
                    onBack = handleBack
                )
                StepProgress(currentStep = state.currentStep, totalSteps = 4, colors = colors)
            }
        },
        bottomBar = {
            val isReview = state.currentStep == 4
            val canSubmit = !isReview || (state.consentTerms && (!state.isMinor || state.guardianConsent))
            AnimatedVisibility(
                visible = !isKeyboardVisible,
                enter = fadeIn(tween(150)) + expandVertically(tween(180, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(100)) + shrinkVertically(tween(140, easing = FastOutSlowInEasing))
            ) {
                BottomActionBar(
                    showBack = state.currentStep > 1,
                    backLabel = copy.back,
                    primaryLabel = if (isReview) copy.submitAction else copy.continueAction,
                    primaryEnabled = canSubmit,
                    isLoading = state.isSubmitting,
                    colors = colors,
                    onBack = { viewModel.goBackStep() },
                    onPrimary = {
                        focusManager.clearFocus()
                        if (isReview) {
                            viewModel.submit(copy)
                        } else {
                            val ok = viewModel.onContinue(copy)
                            if (!ok) {
                                viewModel.uiState.value.fieldErrors.firstErrorMessage()?.let { msg ->
                                    view.announceForAccessibility(msg)
                                }
                            }
                        }
                    },
                    primaryTestTag = if (isReview) "self_reg_submit_button" else "self_reg_continue_button",
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(state.currentStep) {
            scrollState.scrollTo(0)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isOffline) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.warningBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = colors.warningText, modifier = Modifier.size(18.dp))
                            Text(copy.offlineNotice, style = DojoProfileType.caption.copy(fontSize = 13.sp), color = colors.warningText)
                        }
                    }
                }

                AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("self_register_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.errorText, modifier = Modifier.size(20.dp))
                            Text(
                                text = state.errorMessage.orEmpty(),
                                style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium),
                                color = colors.errorText
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = state.currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(250, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { w -> if (forward) w / 10 else -w / 10 })
                            .togetherWith(
                                fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> if (forward) -w / 14 else w / 14 }
                            )
                    },
                    label = "registration_step_transition"
                ) { step ->
                    when (step) {
                        1 -> Step1AboutYou(
                            state = state,
                            copy = copy,
                            colors = colors,
                            viewModel = viewModel,
                            onOpenPhotoSheet = { showPhotoSheet = true },
                            onSignIn = onBack
                        )
                        2 -> Step2Contact(
                            state = state,
                            copy = copy,
                            colors = colors,
                            viewModel = viewModel
                        )
                        3 -> Step3Safety(
                            state = state,
                            copy = copy,
                            colors = colors,
                            viewModel = viewModel,
                            onPickEmergencyContact = {
                                val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                                runCatching { contactPickerLauncher.launch(pickIntent) }
                            }
                        )
                        else -> Step4Review(
                            state = state,
                            copy = copy,
                            colors = colors,
                            viewModel = viewModel,
                            onOpenTerms = { activeLegalSheet = AccountInfoSheetType.TERMS_CONDITIONS },
                            onOpenPrivacy = { activeLegalSheet = AccountInfoSheetType.PRIVACY_POLICY }
                        )
                    }
                }
                Spacer(Modifier.height(if (isKeyboardVisible) 32.dp else 16.dp))
            }
        }
    }
}

@Composable
private fun Step1AboutYou(
    state: StudentSelfRegisterUiState,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    viewModel: StudentSelfRegisterViewModel,
    onOpenPhotoSheet: () -> Unit,
    onSignIn: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = copy.stepHeadings[0],
                style = DojoProfileType.display.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = copy.requiredNote,
                style = DojoProfileType.body,
                color = colors.inkMuted
            )
        }

        Spacer(Modifier.height(4.dp))

        PhotoPickerAvatar(
            photoUri = state.photoUri,
            initials = SelfRegistrationValidation.buildInitials(state.firstName, state.fatherName),
            addLabel = copy.addPhoto,
            changeLabel = copy.changePhoto,
            colors = colors,
            onClick = onOpenPhotoSheet
        )

        // Ethiopian 3-part name group stacked with 12.dp gaps (no card wrapper)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RegistrationTextField(
                value = state.firstName,
                onValueChange = viewModel::onFirstNameChange,
                label = copy.firstName,
                colors = colors,
                errorText = state.fieldErrors.firstName,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                onBlur = { viewModel.validateStep1Blur("firstName", copy) },
                modifier = Modifier.testTag("self_reg_first_name")
            )
            RegistrationTextField(
                value = state.fatherName,
                onValueChange = viewModel::onFatherNameChange,
                label = copy.fatherName,
                colors = colors,
                errorText = state.fieldErrors.fatherName,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                onBlur = { viewModel.validateStep1Blur("fatherName", copy) },
                modifier = Modifier.testTag("self_reg_father_name")
            )
            RegistrationTextField(
                value = state.grandfatherName,
                onValueChange = viewModel::onGrandfatherNameChange,
                label = copy.grandfatherName,
                colors = colors,
                errorText = state.fieldErrors.grandfatherName,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                onBlur = { viewModel.validateStep1Blur("grandfatherName", copy) },
                modifier = Modifier.testTag("self_reg_grandfather_name")
            )
        }

        Spacer(Modifier.height(4.dp))

        DateOfBirthField(
            isoDate = state.dateOfBirth,
            useEthiopianCalendar = state.useEthiopianCalendar,
            copy = copy,
            colors = colors,
            errorText = state.fieldErrors.dateOfBirth,
            onToggleEthiopianCalendar = viewModel::onToggleEthiopianCalendar,
            onDateSelected = viewModel::onDateOfBirthChange
        )

        SegmentedGenderField(
            selectedGender = state.gender,
            copy = copy,
            colors = colors,
            errorText = state.fieldErrors.gender,
            onSelect = viewModel::onGenderChange
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(copy.alreadyHaveAccount, style = DojoProfileType.body, color = colors.inkMuted)
            TextButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(copy.signInAction, color = colors.inkPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Step2Contact(
    state: StudentSelfRegisterUiState,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    viewModel: StudentSelfRegisterViewModel
) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            text = copy.stepHeadings[1],
            style = DojoProfileType.display.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
            color = colors.inkPrimary,
            modifier = Modifier.semantics { heading() }
        )

        EthiopianPhoneField(
            digits = state.phoneDigits,
            onDigitsChange = viewModel::onPhoneDigitsChange,
            label = copy.phoneLabel,
            colors = colors,
            errorText = state.fieldErrors.phone,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            onBlur = { viewModel.validatePhoneBlur(copy) },
            modifier = Modifier.testTag("self_reg_phone")
        )

        RegistrationTextField(
            value = state.address,
            onValueChange = viewModel::onAddressChange,
            label = copy.addressLabel,
            helperText = copy.addressHelper,
            colors = colors,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.testTag("self_reg_address")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Step3Safety(
    state: StudentSelfRegisterUiState,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    viewModel: StudentSelfRegisterViewModel,
    onPickEmergencyContact: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Text(
            text = copy.stepHeadings[2],
            style = DojoProfileType.display.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
            color = colors.inkPrimary,
            modifier = Modifier.semantics { heading() }
        )

        // Emergency contact group
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = copy.emergencyHeading,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
            RegistrationTextField(
                value = state.emergencyContact,
                onValueChange = viewModel::onEmergencyContactChange,
                label = copy.emergencyName,
                colors = colors,
                errorText = state.fieldErrors.emergencyContact,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.testTag("self_reg_emergency_contact")
            )
            SimpleDropdownField(
                value = state.emergencyRelationship,
                options = copy.relationshipOptions,
                label = copy.emergencyRelationship,
                colors = colors,
                errorText = state.fieldErrors.emergencyRelationship,
                onSelect = viewModel::onEmergencyRelationshipChange,
                modifier = Modifier.testTag("self_reg_emergency_relationship")
            )
            EthiopianPhoneField(
                digits = state.emergencyPhoneDigits,
                onDigitsChange = viewModel::onEmergencyPhoneDigitsChange,
                label = copy.emergencyPhone,
                colors = colors,
                errorText = state.fieldErrors.emergencyPhone,
                onPickContact = onPickEmergencyContact,
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.testTag("self_reg_emergency_phone")
            )
        }

        // Guardian section ONLY for minors (age < 18)
        AnimatedVisibility(
            visible = state.isMinor,
            enter = fadeIn(tween(220)) + expandVertically(tween(240)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
        ) {
            Column(
                modifier = Modifier.testTag("self_reg_guardian_section"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = colors.hairline)
                Text(
                    text = copy.guardianHeading,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary
                )
                Text(
                    text = copy.guardianReason,
                    style = DojoProfileType.body,
                    color = colors.inkSecondary
                )
                RegistrationTextField(
                    value = state.guardianName,
                    onValueChange = viewModel::onGuardianNameChange,
                    label = copy.guardianName,
                    colors = colors,
                    errorText = state.fieldErrors.guardianName,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("self_reg_guardian_name")
                )
                EthiopianPhoneField(
                    digits = state.guardianPhoneDigits,
                    onDigitsChange = viewModel::onGuardianPhoneDigitsChange,
                    label = copy.guardianPhone,
                    colors = colors,
                    errorText = state.fieldErrors.guardianPhone,
                    modifier = Modifier.testTag("self_reg_guardian_phone")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.onGuardianConsentChange(!state.guardianConsent) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.guardianConsent,
                        onCheckedChange = viewModel::onGuardianConsentChange,
                        colors = CheckboxDefaults.colors(checkedColor = colors.inkPrimary, checkmarkColor = colors.buttonInk),
                        modifier = Modifier.testTag("self_reg_guardian_consent")
                    )
                    Text(
                        text = copy.guardianConsent,
                        style = DojoProfileType.body,
                        color = colors.inkPrimary
                    )
                }
                if (!state.fieldErrors.guardianConsent.isNullOrBlank()) {
                    Text(
                        text = state.fieldErrors.guardianConsent.orEmpty(),
                        style = DojoProfileType.caption.copy(fontWeight = FontWeight.Medium),
                        color = colors.errorText
                    )
                }
            }
        }

        // Optional health & weight
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RegistrationTextField(
                value = state.healthNotes,
                onValueChange = viewModel::onHealthNotesChange,
                label = copy.healthNotesLabel,
                helperText = copy.healthNotesHelper,
                colors = colors,
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.testTag("self_reg_notes")
            )
            RegistrationTextField(
                value = state.weightKgInput,
                onValueChange = viewModel::onWeightKgChange,
                label = copy.weightLabel,
                suffixText = "kg",
                colors = colors,
                errorText = state.fieldErrors.weightKg,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.testTag("self_reg_weight")
            )
        }

        // Optional prior experience
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = copy.experienceQuestion,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
            val expOptions = listOf(false to copy.expNever, true to copy.expYes)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                expOptions.forEachIndexed { idx, (isYes, label) ->
                    SegmentedButton(
                        selected = state.hasPriorTraining == isYes,
                        onClick = { viewModel.onHasPriorTrainingChange(isYes) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.inkPrimary,
                            activeContentColor = colors.buttonInk,
                            inactiveContainerColor = Color.Transparent,
                            inactiveContentColor = colors.inkPrimary,
                            activeBorderColor = colors.inkPrimary,
                            inactiveBorderColor = colors.hairline
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(label, style = DojoProfileType.body)
                    }
                }
            }
            AnimatedVisibility(visible = state.hasPriorTraining) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RegistrationTextField(
                        value = state.priorStyle,
                        onValueChange = viewModel::onPriorStyleChange,
                        label = copy.priorStyle,
                        colors = colors,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
                    )
                    SimpleDropdownField(
                        value = state.priorBelt,
                        options = copy.beltOptions,
                        label = copy.priorBelt,
                        colors = colors,
                        onSelect = viewModel::onPriorBeltChange
                    )
                }
            }
        }
    }
}

@Composable
private fun Step4Review(
    state: StudentSelfRegisterUiState,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    viewModel: StudentSelfRegisterViewModel,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val dual = remember(state.dateOfBirth) { EthiopianCalendarHelper.formatDualDate(state.dateOfBirth) }
    val dobSummary = dual?.let { (g, e) -> "$g · $e" }.orEmpty()
    val ageSuffix = state.computedAge?.let { " (${copy.yearsOld(it)})" }.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            text = copy.reviewHeading,
            style = DojoProfileType.display.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
            color = colors.inkPrimary,
            modifier = Modifier.semantics { heading() }
        )

        ReviewGroup(
            title = copy.stepNames[0],
            editLabel = copy.edit,
            colors = colors,
            onEdit = { viewModel.jumpToStepFromReview(1) },
            rows = listOf(
                copy.firstName to state.fullName,
                copy.dobLabel to "$dobSummary$ageSuffix",
                copy.genderLabel to when (state.gender) {
                    "MALE" -> copy.male
                    "FEMALE" -> copy.female
                    else -> ""
                }
            )
        )

        ReviewGroup(
            title = copy.stepNames[1],
            editLabel = copy.edit,
            colors = colors,
            onEdit = { viewModel.jumpToStepFromReview(2) },
            rows = buildList {
                add(copy.phoneLabel to "+251 ${SelfRegistrationValidation.formatEthiopianLocalDisplay(state.phoneDigits)}")
                if (state.address.isNotBlank()) add(copy.addressLabel to state.address)
            }
        )

        ReviewGroup(
            title = copy.stepNames[2],
            editLabel = copy.edit,
            colors = colors,
            onEdit = { viewModel.jumpToStepFromReview(3) },
            rows = buildList {
                add(
                    copy.emergencyHeading to "${state.emergencyContact} (${state.emergencyRelationship})\n" +
                        "+251 ${SelfRegistrationValidation.formatEthiopianLocalDisplay(state.emergencyPhoneDigits)}"
                )
                if (state.isMinor) {
                    add(
                        copy.guardianHeading to "${state.guardianName}\n" +
                            "+251 ${SelfRegistrationValidation.formatEthiopianLocalDisplay(state.guardianPhoneDigits)}"
                    )
                }
                if (state.weightKgInput.isNotBlank()) add(copy.weightLabel to "${state.weightKgInput} kg")
                if (state.healthNotes.isNotBlank()) add(copy.healthNotesLabel to state.healthNotes)
                if (state.hasPriorTraining) {
                    add(
                        copy.experienceQuestion to listOf(state.priorStyle, state.priorBelt)
                            .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { copy.expYes }
                    )
                }
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(copy.pinSectionTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
            Text(copy.pinHelper, style = DojoProfileType.caption, color = colors.inkMuted)
            RegistrationTextField(value = state.pin, onValueChange = viewModel::onPinChange, label = copy.pinLabel, colors = colors, errorText = state.fieldErrors.pin, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next), visualTransformation = PasswordVisualTransformation(), modifier = Modifier.testTag("self_reg_pin"))
            RegistrationTextField(value = state.confirmPin, onValueChange = viewModel::onConfirmPinChange, label = copy.confirmPinLabel, colors = colors, errorText = state.fieldErrors.confirmPin, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done), visualTransformation = PasswordVisualTransformation(), modifier = Modifier.testTag("self_reg_confirm_pin"))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { viewModel.onConsentTermsChange(!state.consentTerms) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.consentTerms,
                    onCheckedChange = viewModel::onConsentTermsChange,
                    colors = CheckboxDefaults.colors(checkedColor = colors.inkPrimary, checkmarkColor = colors.buttonInk),
                    modifier = Modifier.testTag("self_reg_consent_terms")
                )
                Text(copy.consentTerms, style = DojoProfileType.body, color = colors.inkPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(start = 36.dp)) {
                TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(copy.termsLabel, style = DojoProfileType.caption.copy(fontWeight = FontWeight.SemiBold), color = colors.inkSecondary)
                }
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(copy.privacyLabel, style = DojoProfileType.caption.copy(fontWeight = FontWeight.SemiBold), color = colors.inkSecondary)
                }
            }
            if (state.isMinor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.onGuardianConsentChange(!state.guardianConsent) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.guardianConsent,
                        onCheckedChange = viewModel::onGuardianConsentChange,
                        colors = CheckboxDefaults.colors(checkedColor = colors.inkPrimary, checkmarkColor = colors.buttonInk)
                    )
                    Text(copy.consentGuardianReview, style = DojoProfileType.body, color = colors.inkPrimary)
                }
            }
        }
    }
}

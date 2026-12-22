package com.example.ui.screens.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.ui.screens.student.DojoProfileColors
import com.example.ui.screens.student.DojoProfileType

/**
 * Edge-to-edge small M3 top app bar on warm paper / deep ink.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RegistrationTopBar(
    title: String,
    subtitle: String,
    colors: DojoProfileColors,
    onBack: () -> Unit
) {
    TopAppBar(
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = DojoProfileType.title.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = DojoProfileType.caption.copy(fontSize = 12.sp),
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("self_register_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.inkPrimary
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            navigationIconContentColor = colors.inkPrimary,
            titleContentColor = colors.inkPrimary
        )
    )
}

/**
 * Slim 4-segment progress bar with 200ms fill animation and muted gold highlight on the active segment.
 */
@Composable
internal fun StepProgress(
    currentStep: Int,
    totalSteps: Int = 4,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("self_reg_step_progress"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (step in 1..totalSteps) {
            val targetColor = when {
                step < currentStep -> colors.inkPrimary
                step == currentStep -> colors.goldHighlight
                else -> colors.hairline
            }
            val barColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(durationMillis = 200),
                label = "step_progress_$step"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

/**
 * Circular 96.dp optional photo picker with initials-only placeholder (no person icon).
 */
@Composable
internal fun PhotoPickerAvatar(
    photoUri: String,
    initials: String,
    addLabel: String,
    changeLabel: String,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (photoUri.isNotBlank()) colors.goldHighlight else colors.hairline, CircleShape)
                .background(colors.surfaceContainerLow)
                .clickable(onClick = onClick)
                .semantics { contentDescription = if (photoUri.isBlank()) addLabel else changeLabel }
                .testTag("self_reg_photo_picker"),
            contentAlignment = Alignment.Center
        ) {
            if (photoUri.isNotBlank()) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Selected member photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    style = DojoProfileType.display.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.inkSecondary
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(
                onClick = onClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (photoUri.isBlank()) addLabel else changeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary
                )
            }
        }
    }
}

/**
 * Clean M3 OutlinedTextField: 12.dp corners, floating label, NO leading icons, tabular numerals,
 * inline specific error with error icon, validate-on-blur callback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RegistrationTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier,
    helperText: String? = null,
    errorText: String? = null,
    suffixText: String? = null,
    prefixText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = 1,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onBlur: (() -> Unit)? = null,
    onClickWhenReadOnly: (() -> Unit)? = null
) {
    var hadFocus by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val isError = !errorText.isNullOrBlank()
    val fieldShape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
    ) {
        val textFieldModifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focus ->
                if (focus.isFocused) {
                    scope.launch {
                        delay(160)
                        bringIntoViewRequester.bringIntoView()
                    }
                }
                if (hadFocus && !focus.isFocused) onBlur?.invoke()
                hadFocus = focus.isFocused
            }
            .then(
                if (isError) Modifier.semantics { error(errorText.orEmpty()) } else Modifier
            )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            isError = isError,
            label = { Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            prefix = prefixText?.let { p ->
                {
                    Text(
                        text = p,
                        style = DojoProfileType.value.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        color = colors.inkSecondary
                    )
                }
            },
            suffix = suffixText?.let { s ->
                {
                    Text(
                        text = s,
                        style = DojoProfileType.body,
                        color = colors.inkMuted
                    )
                }
            },
            trailingIcon = trailingIcon ?: if (value.isNotEmpty() && !readOnly && singleLine) {
                {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            textStyle = DojoProfileType.value.copy(fontSize = 16.sp, fontFeatureSettings = "tnum"),
            shape = fieldShape,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.inkPrimary,
                unfocusedBorderColor = colors.hairline,
                focusedLabelColor = colors.inkPrimary,
                unfocusedLabelColor = colors.inkMuted,
                cursorColor = colors.inkPrimary,
                errorBorderColor = colors.errorText,
                errorLabelColor = colors.errorText,
                focusedTextColor = colors.inkPrimary,
                unfocusedTextColor = colors.inkPrimary,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            ),
            modifier = textFieldModifier
        )
        if (onClickWhenReadOnly != null && readOnly) {
            Spacer(Modifier.height(0.dp))
        }
        if (isError) {
            Row(
                modifier = Modifier.padding(start = 4.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.errorText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = errorText.orEmpty(),
                    style = DojoProfileType.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    color = colors.errorText
                )
            }
        } else if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = DojoProfileType.caption.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                color = colors.inkMuted,
                modifier = Modifier.padding(start = 4.dp, top = 10.dp)
            )
        }
    }
}

/**
 * Ethiopian phone field: non-editable +251 prefix, 9 digits formatted as "9XX XXX XXX",
 * normalizes pasted 09/07/+251 values. Optional contacts-picker icon on emergency phone.
 */
@Composable
internal fun EthiopianPhoneField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    label: String,
    colors: DojoProfileColors,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onPickContact: (() -> Unit)? = null,
    onBlur: (() -> Unit)? = null
) {
    val formatted = SelfRegistrationValidation.formatEthiopianLocalDisplay(digits)
    RegistrationTextField(
        value = formatted,
        onValueChange = { raw ->
            onDigitsChange(SelfRegistrationValidation.normalizeEthiopianLocalDigits(raw))
        },
        label = label,
        prefixText = "+251 ",
        colors = colors,
        errorText = errorText,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = imeAction
        ),
        keyboardActions = keyboardActions,
        trailingIcon = if (onPickContact != null) {
            {
                IconButton(onClick = onPickContact) {
                    Icon(
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = "Pick from contacts",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        onBlur = onBlur,
        modifier = modifier
    )
}

/**
 * M3 SingleChoiceSegmentedButtonRow for gender with NOTHING preselected.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SegmentedGenderField(
    selectedGender: String,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    errorText: String?,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = copy.genderLabel,
            style = DojoProfileType.label.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = if (!errorText.isNullOrBlank()) colors.errorText else colors.inkSecondary
        )
        val options = listOf("MALE" to copy.male, "FEMALE" to copy.female)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { idx, (code, label) ->
                val isSelected = selectedGender == code
                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelect(code) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.inkPrimary,
                        activeContentColor = colors.buttonInk,
                        inactiveContainerColor = Color.Transparent,
                        inactiveContentColor = colors.inkPrimary,
                        activeBorderColor = colors.inkPrimary,
                        inactiveBorderColor = if (!errorText.isNullOrBlank()) colors.errorText else colors.hairline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("self_reg_gender_${code.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = DojoProfileType.body.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                    )
                }
            }
        }
        if (!errorText.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.errorText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = errorText,
                    style = DojoProfileType.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.errorText
                )
            }
        }
    }
}

/**
 * Date of birth read-only field with Ethiopian calendar toggle, dual-date display, and computed age.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateOfBirthField(
    isoDate: String,
    useEthiopianCalendar: Boolean,
    copy: RegistrationCopy,
    colors: DojoProfileColors,
    errorText: String?,
    onToggleEthiopianCalendar: (Boolean) -> Unit,
    onDateSelected: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val dual = remember(isoDate) { EthiopianCalendarHelper.formatDualDate(isoDate) }
    val age = remember(isoDate) { SelfRegistrationValidation.computeAgeYears(isoDate) }
    val displayValue = when {
        dual == null -> ""
        useEthiopianCalendar -> dual.second
        else -> dual.first
    }
    val helper = if (dual != null) {
        val base = "${dual.first} · ${dual.second}"
        if (age != null) "$base · ${copy.yearsOld(age)}" else base
    } else null

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            RegistrationTextField(
                value = displayValue,
                onValueChange = {},
                readOnly = true,
                label = copy.dobLabel,
                helperText = helper,
                errorText = errorText,
                colors = colors,
                trailingIcon = {
                    IconButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.testTag("self_reg_dob_picker_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Choose date of birth",
                            tint = colors.inkMuted
                        )
                    }
                },
                modifier = Modifier.testTag("self_reg_dob")
            )
            // Transparent overlay makes the whole read-only field reliably open the date picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showPicker = true }
                    )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggleEthiopianCalendar(!useEthiopianCalendar) }
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = copy.useEthiopianCalendar,
                style = DojoProfileType.body,
                color = colors.inkSecondary
            )
            Switch(
                checked = useEthiopianCalendar,
                onCheckedChange = onToggleEthiopianCalendar,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.buttonInk,
                    checkedTrackColor = colors.inkPrimary,
                    uncheckedThumbColor = colors.inkMuted,
                    uncheckedTrackColor = Color.Transparent,
                    uncheckedBorderColor = colors.inkMuted
                ),
                modifier = Modifier.testTag("self_reg_eth_calendar_toggle")
            )
        }
    }

    if (showPicker) {
        if (useEthiopianCalendar) {
            EthiopianDatePickerDialog(
                initialIsoDate = isoDate,
                copy = copy,
                colors = colors,
                onConfirm = { newIso ->
                    onDateSelected(newIso)
                    showPicker = false
                },
                onDismiss = { showPicker = false }
            )
        } else {
            val initialMillis = remember(isoDate) { SelfRegistrationValidation.parseIsoToUtcMillis(isoDate) }
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
            DatePickerDialog(
                onDismissRequest = { showPicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                onDateSelected(SelfRegistrationValidation.utcMillisToIso(millis))
                            }
                            showPicker = false
                        }
                    ) {
                        Text(copy.applyDate, color = colors.inkPrimary, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPicker = false }) {
                        Text(copy.cancel, color = colors.inkMuted)
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }
}

/**
 * Simple M3 dropdown field (used for Relationship and Last belt color).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimpleDropdownField(
    value: String,
    options: List<String>,
    label: String,
    colors: DojoProfileColors,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    errorText: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                isError = !errorText.isNullOrBlank(),
                label = { Text(label) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                shape = RoundedCornerShape(12.dp),
                textStyle = DojoProfileType.value.copy(fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.inkPrimary,
                    unfocusedBorderColor = colors.hairline,
                    focusedLabelColor = colors.inkPrimary,
                    unfocusedLabelColor = colors.inkMuted,
                    errorBorderColor = colors.errorText,
                    errorLabelColor = colors.errorText,
                    focusedTextColor = colors.inkPrimary,
                    unfocusedTextColor = colors.inkPrimary
                ),
                modifier = modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.surface
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, style = DojoProfileType.value, color = colors.inkPrimary) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
        if (!errorText.isNullOrBlank()) {
            Row(
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.errorText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = errorText,
                    style = DojoProfileType.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.errorText
                )
            }
        }
    }
}

/**
 * Review summary block separated by hairlines (no shadowed cards).
 */
@Composable
internal fun ReviewGroup(
    title: String,
    editLabel: String,
    rows: List<Pair<String, String>>,
    colors: DojoProfileColors,
    onEdit: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
            TextButton(
                onClick = onEdit,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = editLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary
                )
            }
        }
        rows.forEachIndexed { index, (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = DojoProfileType.body,
                    color = colors.inkMuted,
                    modifier = Modifier.weight(0.42f)
                )
                Text(
                    text = value.ifBlank { "—" },
                    style = DojoProfileType.body.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    color = colors.inkPrimary,
                    modifier = Modifier.weight(0.58f)
                )
            }
            if (index < rows.lastIndex) {
                HorizontalDivider(color = colors.hairline.copy(alpha = 0.7f))
            }
        }
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = colors.hairline)
    }
}

/**
 * Sticky bottom bar riding above the keyboard: Back text button + ink navy primary button (full width on Step 1).
 */
@Composable
internal fun BottomActionBar(
    showBack: Boolean,
    backLabel: String,
    primaryLabel: String,
    primaryEnabled: Boolean,
    isLoading: Boolean,
    colors: DojoProfileColors,
    onBack: () -> Unit,
    onPrimary: () -> Unit,
    primaryTestTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = colors.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = colors.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showBack) {
                    TextButton(
                        onClick = onBack,
                        enabled = !isLoading,
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = backLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkSecondary
                        )
                    }
                }
                Button(
                    onClick = onPrimary,
                    enabled = primaryEnabled && !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.inkPrimary,
                        contentColor = colors.buttonInk,
                        disabledContainerColor = colors.hairline,
                        disabledContentColor = colors.inkMuted
                    ),
                    border = if (!primaryEnabled) BorderStroke(1.dp, colors.hairline) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag(primaryTestTag)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = colors.buttonInk,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

package com.example.ui.screens.student

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyThemeMode
import com.example.ui.theme.NotoSansEthiopicFontFamily

/**
 * Native M3 Large collapsing top app bar on warm paper / deep ink.
 * Single concise title ("Settings"), back arrow, no eyebrow, no subtitle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsLargeTopAppBar(
    title: String,
    colors: DojoProfileColors,
    scrollBehavior: TopAppBarScrollBehavior,
    onBack: (() -> Unit)?
) {
    val activeFont = remember(title) {
        if (title.any { it in '\u1200'..'\u137F' }) NotoSansEthiopicFontFamily else DojoProfileType.display.fontFamily
    }
    LargeTopAppBar(
        title = {
            Text(
                text = title,
                style = DojoProfileType.display.copy(
                    fontFamily = activeFont,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.inkPrimary
                    )
                }
            }
        },
        colors = TopAppBarDefaults.largeTopAppBarColors(
            containerColor = colors.background,
            scrolledContainerColor = colors.headerSurface,
            navigationIconContentColor = colors.inkPrimary,
            titleContentColor = colors.inkPrimary
        ),
        scrollBehavior = scrollBehavior
    )
}

/**
 * Account summary row replacing the monospace ID pill.
 * Tap opens Profile; long-press copies Student ID.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingsAccountSummaryRow(
    fullName: String,
    roleLabel: String,
    studentId: String,
    photoUrl: String,
    beltAccent: DojoBeltAccent,
    colors: DojoProfileColors,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(DojoProfileSpacing.groupOuterRadius)
    Surface(
        shape = shape,
        color = colors.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                contentDescription = "$fullName, $roleLabel, ID $studentId. Tap to open profile. Long press to copy ID."
            }
            .testTag("student_account_role_badge")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DojoMemberAvatar(
                fullName = fullName,
                photoUrl = photoUrl,
                ringColor = beltAccent.ringColor,
                surfaceColor = colors.surface,
                initialsColor = colors.inkPrimary,
                size = 48.dp,
                ringWidth = 2.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = fullName,
                    style = DojoProfileType.value.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$roleLabel · ID $studentId",
                    style = DojoProfileType.body.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Sentence-case M3 section header in the belt-derived accent color. No all-caps, no letter spacing.
 */
@Composable
internal fun SettingsSectionHeader(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        color = accentColor,
        modifier = modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .semantics { heading() }
    )
}

/**
 * Computes the M3 grouped-list corner shape for a row at [index] of [count].
 * Outer corners: 20.dp. Inner corners between adjacent rows: 6.dp.
 */
internal fun groupedItemShape(index: Int, count: Int): Shape {
    val outer = DojoProfileSpacing.groupOuterRadius
    val inner = DojoProfileSpacing.groupInnerRadius
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer, topEnd = outer,
            bottomStart = inner, bottomEnd = inner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner, topEnd = inner,
            bottomStart = outer, bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

/**
 * Material 3 grouped settings container using 2.dp gap and tonal surface rows.
 * Zero shadows, zero nested cards.
 */
@Composable
internal fun SettingsGroup(
    modifier: Modifier = Modifier,
    items: List<@Composable (Shape) -> Unit>
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DojoProfileSpacing.xxs)
    ) {
        items.forEachIndexed { index, itemContent ->
            itemContent(groupedItemShape(index, items.size))
        }
    }
}

/**
 * Native M3 ListItem-style row for Settings.
 * Monochrome `onSurfaceVariant` icon (no colored tiles), min 56dp / 72dp two-line, full-row tappable.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingsItem(
    headline: String,
    colors: DojoProfileColors,
    shape: Shape,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIndent: Dp = 0.dp,
    headlineColor: Color = colors.inkPrimary,
    showChevron: Boolean = false,
    showExternalLink: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.45f,
        animationSpec = tween(150),
        label = "settings_item_alpha"
    )
    val minHeight = if (supportingText != null) 72.dp else 56.dp

    val clickModifier = when {
        !enabled -> Modifier
        onClick != null || onLongClick != null -> Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
        else -> Modifier
    }

    Surface(
        shape = shape,
        color = colors.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickModifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(start = 16.dp + leadingIndent, end = 16.dp, top = 12.dp, bottom = 12.dp)
                .alpha(alpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = headline,
                    style = DojoProfileType.value.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = headlineColor
                )
                if (!supportingText.isNullOrBlank()) {
                    Text(
                        text = supportingText,
                        style = DojoProfileType.body.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.inkMuted
                    )
                }
            }
            when {
                trailing != null -> trailing()
                showExternalLink -> Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Opens external link",
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
                showChevron -> Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Standard M3 Switch row with thumb check icon, accent ON track, outlined OFF track,
 * full-row toggle target, haptic tick, 150ms dimmed disabled state, and combined TalkBack label.
 */
@Composable
internal fun SettingsSwitchItem(
    headline: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: DojoProfileColors,
    accentColor: Color,
    shape: Shape,
    copy: SettingsCopy,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIndent: Dp = 0.dp,
    enabled: Boolean = true,
    switchTestTag: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.42f,
        animationSpec = tween(150),
        label = "switch_row_alpha"
    )
    val minHeight = if (supportingText != null) 72.dp else 56.dp
    val stateLabel = if (checked) copy.switchOn else copy.switchOff
    val a11yDescription = buildString {
        append(headline)
        if (!supportingText.isNullOrBlank()) {
            append(", ")
            append(supportingText)
        }
        append(", switch, ")
        append(stateLabel)
    }

    val toggleAction: () -> Unit = {
        if (enabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(!checked)
        }
    }

    val checkedThumbColor by animateColorAsState(
        targetValue = if (colors.isDark) Color(0xFF0F172A) else Color.White,
        animationSpec = tween(150),
        label = "switch_thumb_color"
    )

    Surface(
        shape = shape,
        color = colors.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = toggleAction
            )
            .semantics(mergeDescendants = true) {
                contentDescription = a11yDescription
                stateDescription = stateLabel
            }
            .then(if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(start = 16.dp + leadingIndent, end = 16.dp, top = 12.dp, bottom = 12.dp)
                .alpha(alpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = headline,
                    style = DojoProfileType.value.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.inkPrimary
                )
                if (!supportingText.isNullOrBlank()) {
                    Text(
                        text = supportingText,
                        style = DojoProfileType.body.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.inkMuted
                    )
                }
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.CenterEnd
            ) {
                Switch(
                    checked = checked,
                    onCheckedChange = { newValue ->
                        if (enabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(newValue)
                        }
                    },
                    enabled = enabled,
                    thumbContent = if (checked) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        }
                    } else null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = checkedThumbColor,
                        checkedTrackColor = accentColor,
                        checkedBorderColor = accentColor,
                        checkedIconColor = accentColor,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = Color.Transparent,
                        uncheckedBorderColor = colors.inkMuted,
                        disabledCheckedTrackColor = accentColor.copy(alpha = 0.4f),
                        disabledCheckedThumbColor = checkedThumbColor.copy(alpha = 0.7f),
                        disabledCheckedBorderColor = Color.Transparent,
                        disabledUncheckedTrackColor = Color.Transparent,
                        disabledUncheckedBorderColor = colors.inkMuted.copy(alpha = 0.4f),
                        disabledUncheckedThumbColor = colors.inkMuted.copy(alpha = 0.4f)
                    )
                )
            }
        }
    }
}

/**
 * Tonal inline banner shown when OS notification permission is disabled.
 * 12.dp radius, warning icon, one crisp action button.
 */
@Composable
internal fun SettingsPermissionBanner(
    title: String,
    actionLabel: String,
    colors: DojoProfileColors,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    isOfflineBanner: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(DojoProfileSpacing.bannerRadius),
        color = colors.warningBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isOfflineBanner) "settings_offline_banner" else "settings_notif_permission_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isOfflineBanner) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = colors.warningText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = DojoProfileType.body.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.warningText,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel.isNotBlank()) {
                TextButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.warningText
                    )
                }
            }
        }
    }
}

/**
 * Quiet danger row used for Sign out and Delete account.
 */
@Composable
internal fun SettingsDangerRow(
    label: String,
    colors: DojoProfileColors,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Surface(
        shape = shape,
        color = colors.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.errorText,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = label,
                style = DojoProfileType.value.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.errorText
            )
        }
    }
}

/**
 * M3 AlertDialog (28.dp radius, pill buttons) for choosing Theme mode.
 */
@Composable
internal fun ThemePickerDialog(
    selectedMode: AcademyThemeMode,
    copy: SettingsCopy,
    colors: DojoProfileColors,
    accentColor: Color,
    onSelect: (AcademyThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DojoProfileSpacing.dialogRadius),
        containerColor = colors.surface,
        titleContentColor = colors.inkPrimary,
        textContentColor = colors.inkSecondary,
        title = {
            Text(
                text = copy.theme,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                AcademyThemeMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(mode) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 8.dp)
                            .testTag("student_theme_mode_${mode.code}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = accentColor,
                                unselectedColor = colors.inkMuted
                            )
                        )
                        Text(
                            text = copy.themeLabel(mode),
                            style = DojoProfileType.value.copy(fontSize = 16.sp),
                            color = colors.inkPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = copy.cancel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor
                )
            }
        }
    )
}

/**
 * M3 ModalBottomSheet with drag handle for instant language selection.
 * Uses native script names with Noto Sans Ethiopic explicitly applied to Amharic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguagePickerSheet(
    selectedLanguage: AcademyLanguage,
    copy: SettingsCopy,
    colors: DojoProfileColors,
    accentColor: Color,
    onSelect: (AcademyLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.45f)) },
        modifier = Modifier.testTag("settings_language_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
                .selectableGroup()
        ) {
            Text(
                text = copy.language,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            AcademyLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                val labelFont = if (lang == AcademyLanguage.AM) {
                    NotoSansEthiopicFontFamily
                } else {
                    DojoProfileType.value.fontFamily
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelect(lang) },
                            role = Role.RadioButton
                        )
                        .padding(horizontal = 12.dp)
                        .testTag("student_lang_${lang.code}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = accentColor,
                            unselectedColor = colors.inkMuted
                        )
                    )
                    Text(
                        text = lang.nativeLabel,
                        style = DojoProfileType.value.copy(
                            fontFamily = labelFont,
                            fontSize = 16.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = colors.inkPrimary
                    )
                }
            }
        }
    }
}

/**
 * Contact support sheet with real Email, Call, and Telegram intents.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactSupportSheet(
    copy: SettingsCopy,
    colors: DojoProfileColors,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.45f)) },
        modifier = Modifier.testTag("settings_contact_support_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = copy.contactSupport,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SettingsGroup(
                items = listOf(
                    { shape ->
                        SettingsItem(
                            headline = "Telegram",
                            supportingText = "@BirukTaekwondoAcademyBot",
                            leadingIcon = Icons.AutoMirrored.Rounded.Send,
                            colors = colors,
                            shape = shape,
                            showExternalLink = true,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BirukTaekwondoAcademyBot"))
                                    )
                                }
                                onDismiss()
                            }
                        )
                    },
                    { shape ->
                        SettingsItem(
                            headline = "Dojang Desk",
                            supportingText = "Speak with the Registration Officer or Administration before or after class",
                            leadingIcon = Icons.Rounded.Call,
                            colors = colors,
                            shape = shape,
                            onClick = onDismiss
                        )
                    },
                    { shape ->
                        SettingsItem(
                            headline = "Send diagnostics",
                            supportingText = "Share app version and connection status via any app",
                            leadingIcon = Icons.Rounded.Email,
                            colors = colors,
                            shape = shape,
                            showExternalLink = true,
                            onClick = {
                                runCatching {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Biruk Taekwondo Diagnostics")
                                        putExtra(Intent.EXTRA_TEXT, "Biruk Taekwondo Academy app support request")
                                    }
                                    context.startActivity(Intent.createChooser(share, copy.contactSupport))
                                }
                                onDismiss()
                            }
                        )
                    }
                )
            )
        }
    }
}

/**
 * Confirmation dialog for signing out of the current device.
 */
@Composable
internal fun SignOutConfirmDialog(
    copy: SettingsCopy,
    colors: DojoProfileColors,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DojoProfileSpacing.dialogRadius),
        containerColor = colors.surface,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = colors.errorText
            )
        },
        title = {
            Text(
                text = copy.signOutTitle,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
        },
        text = {
            Text(
                text = copy.signOutMessage,
                style = DojoProfileType.body,
                color = colors.inkSecondary
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = copy.cancel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorText,
                    contentColor = if (colors.isDark) Color(0xFF3D1D1E) else Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("student_confirm_logout_button")
            ) {
                Text(
                    text = copy.signOut,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    )
}

/**
 * Two-step Google Play–compliant Delete Account dialog with clear explanation and typed DELETE confirmation.
 */
@Composable
internal fun DeleteAccountTwoStepDialog(
    studentId: String,
    copy: SettingsCopy,
    colors: DojoProfileColors,
    onConfirmRequest: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var typedConfirmation by remember { mutableStateOf("") }
    val isConfirmed = typedConfirmation.trim().equals("DELETE", ignoreCase = false)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DojoProfileSpacing.dialogRadius),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (step == 1) copy.deleteStep1Title else copy.deleteStep2Title,
                style = DojoProfileType.title.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (step == 1) copy.deleteStep1Message else copy.deleteStep2Message,
                    style = DojoProfileType.body,
                    color = colors.inkSecondary
                )
                if (step == 2) {
                    Text(
                        text = "ID $studentId",
                        style = DojoProfileType.label.copy(fontFeatureSettings = "tnum"),
                        color = colors.inkMuted
                    )
                    OutlinedTextField(
                        value = typedConfirmation,
                        onValueChange = { typedConfirmation = it },
                        placeholder = { Text(copy.deleteTypeHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(DojoProfileSpacing.controlRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input")
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = copy.cancel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkSecondary
                )
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorContainer,
                        contentColor = colors.errorText
                    ),
                    border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("delete_account_step1_continue")
                ) {
                    Text(
                        text = copy.deleteContinue,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            } else {
                Button(
                    onClick = onConfirmRequest,
                    enabled = isConfirmed,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorText,
                        contentColor = if (colors.isDark) Color(0xFF3D1D1E) else Color.White,
                        disabledContainerColor = colors.hairline,
                        disabledContentColor = colors.inkMuted
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("delete_account_step2_confirm")
                ) {
                    Text(
                        text = copy.deleteConfirmAction,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    )
}

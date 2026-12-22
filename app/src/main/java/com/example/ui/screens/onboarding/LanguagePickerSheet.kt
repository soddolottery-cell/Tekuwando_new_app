package com.example.ui.screens.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.AcademyLanguage
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansEthiopicFontFamily
import com.example.ui.theme.WarmPaperBg

enum class LanguageChipStyle {
    /** Tonal dark translucent chip placed over hero art / photography. */
    OVER_ART,

    /** Flat tonal chip placed on warm paper or dark ink surfaces. */
    FLAT
}

/**
 * Shared language switcher chip: globe + native language name + chevron.
 * Reserves a minimum 48dp touch target and announces clearly to TalkBack.
 */
@Composable
fun LanguageChip(
    language: AcademyLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: LanguageChipStyle = LanguageChipStyle.FLAT,
    palette: FirstRunPalette = FirstRunPalette.forTheme(false)
) {
    val containerColor = when (style) {
        LanguageChipStyle.OVER_ART -> Color(0xCC0F172A)
        LanguageChipStyle.FLAT -> palette.surface
    }
    val contentColor = when (style) {
        LanguageChipStyle.OVER_ART -> WarmPaperBg
        LanguageChipStyle.FLAT -> palette.onSurface
    }
    val mutedColor = when (style) {
        LanguageChipStyle.OVER_ART -> WarmPaperBg.copy(alpha = 0.8f)
        LanguageChipStyle.FLAT -> palette.onSurfaceMuted
    }
    val labelFont = if (language == AcademyLanguage.AM) NotoSansEthiopicFontFamily else InterFontFamily

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = FirstRunSpacing.minTouchTarget)
            .semantics {
                role = Role.Button
                contentDescription = "Language: ${language.nativeLabel}. Tap to change."
            },
        shape = RoundedCornerShape(FirstRunSpacing.controlRadius),
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = mutedColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = language.nativeLabel,
                color = contentColor,
                fontFamily = labelFont,
                fontSize = if (language == AcademyLanguage.AM) 14.sp else 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = mutedColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Shared M3 Language bottom sheet used across Onboarding, Login, and Settings.
 * - Real M3 drag handle, 28dp top corners
 * - No outlined card rows, no gold selection fill
 * - Clean tonal selected state + trailing RadioButton
 * - Native name (16sp) + muted English subtitle (14sp) with Noto Sans Ethiopic sizing
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSheet(
    selectedLanguage: AcademyLanguage,
    title: String,
    palette: FirstRunPalette,
    onSelect: (AcademyLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = FirstRunSpacing.sheetRadius,
            topEnd = FirstRunSpacing.sheetRadius
        ),
        containerColor = palette.background,
        contentColor = palette.onSurface,
        tonalElevation = 0.dp,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = palette.hairline)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = FirstRunSpacing.lg)
                .padding(bottom = FirstRunSpacing.lg)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = FirstRunSpacing.md)
            )

            LanguagePickerList(
                selectedLanguage = selectedLanguage,
                palette = palette,
                onSelect = {
                    onSelect(it)
                    onDismiss()
                }
            )
        }
    }
}

@Composable
fun LanguagePickerList(
    selectedLanguage: AcademyLanguage,
    palette: FirstRunPalette,
    onSelect: (AcademyLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        val languages = AcademyLanguage.values()
        languages.forEachIndexed { index, option ->
            val isSelected = option == selectedLanguage
            val englishSubtitle = when (option) {
                AcademyLanguage.EN -> "English"
                AcademyLanguage.AM -> "Amharic"
                AcademyLanguage.OM -> "Oromo"
            }
            val rowFont = if (option == AcademyLanguage.AM) NotoSansEthiopicFontFamily else InterFontFamily

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FirstRunSpacing.controlRadius))
                    .semantics {
                        selected = isSelected
                        role = Role.RadioButton
                    }
                    .clickable { onSelect(option) },
                color = if (isSelected) palette.surface else Color.Transparent,
                shape = RoundedCornerShape(FirstRunSpacing.controlRadius),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = FirstRunSpacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.nativeLabel,
                            fontFamily = rowFont,
                            fontSize = if (option == AcademyLanguage.AM) 16.sp else 16.sp,
                            lineHeight = if (option == AcademyLanguage.AM) 24.sp else 22.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = palette.onSurface
                        )
                        if (option != AcademyLanguage.EN) {
                            Text(
                                text = englishSubtitle,
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                    Spacer(Modifier.width(FirstRunSpacing.sm))
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = palette.onSurface,
                            unselectedColor = palette.onSurfaceMuted.copy(alpha = 0.65f)
                        )
                    )
                }
            }

            if (index < languages.lastIndex && !isSelected && languages[index + 1] != selectedLanguage) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = FirstRunSpacing.md),
                    color = palette.hairline
                )
            }
        }
    }
}

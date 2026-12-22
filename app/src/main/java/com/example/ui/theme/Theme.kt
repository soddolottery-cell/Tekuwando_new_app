package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyTextPack
import com.example.core.i18n.LocalAcademyLanguage
import com.example.core.i18n.LocalAcademyText

private val BirukLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = NavySurface,
    onPrimaryContainer = GoldBright,
    secondary = GoldPrimary,
    onSecondary = NavyDeep,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = NavyDeep,
    tertiary = BrandRed,
    onTertiary = PureWhite,
    tertiaryContainer = RedContainer,
    onTertiaryContainer = ErrorRed,
    background = SoftPorcelain,
    onBackground = SlateDark,
    surface = PureWhite,
    onSurface = SlateDark,
    surfaceVariant = SoftPorcelain,
    onSurfaceVariant = SlateMuted,
    outline = SurfaceDivider,
    outlineVariant = GoldBorder,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorRed
)

private val BirukDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = NavyDeep,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = GoldBright,
    secondary = GoldBright,
    onSecondary = NavyDeep,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = GoldBright,
    tertiary = BrandRed,
    onTertiary = PureWhite,
    tertiaryContainer = DarkErrorContainer,
    onTertiaryContainer = DarkErrorFg,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDivider,
    outlineVariant = NavyBorder,
    error = DarkErrorFg,
    onError = NavyDeep,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkErrorFg
)

@Immutable
data class AcademyExtendedColors(
    val isDark: Boolean,
    val pageBackground: Color,
    val cardSurface: Color,
    val surfaceSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val brandHeading: Color,
    val iconTint: Color,
    val goldChipBg: Color,
    val goldChipFg: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val warningAccent: Color,
    val errorBg: Color,
    val errorFg: Color,
    val infoBg: Color,
    val infoFg: Color
)

@Immutable
data class AcademySpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val screenHorizontal: Dp = 20.dp,
    val sectionGap: Dp = 20.dp,
    val cardPadding: Dp = 20.dp
)

private val LightAcademyColors = AcademyExtendedColors(
    isDark = false,
    pageBackground = SoftPorcelain,
    cardSurface = PureWhite,
    surfaceSubtle = SoftPorcelain,
    textPrimary = SlateDark,
    textSecondary = SlateMuted,
    divider = SurfaceDivider,
    brandHeading = NavyDeep,
    iconTint = NavyDeep,
    goldChipBg = GoldContainer,
    goldChipFg = NavyDeep,
    successBg = SuccessContainer,
    successFg = SuccessGreen,
    warningBg = WarningContainer,
    warningFg = WarningText,
    warningAccent = WarningAmber,
    errorBg = ErrorContainer,
    errorFg = ErrorRed,
    infoBg = InfoContainer,
    infoFg = InfoBlue
)

private val DarkAcademyColors = AcademyExtendedColors(
    isDark = true,
    pageBackground = DarkBackground,
    cardSurface = DarkSurface,
    surfaceSubtle = DarkSurfaceElevated,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    divider = DarkDivider,
    brandHeading = GoldBright,
    iconTint = GoldBright,
    goldChipBg = DarkGoldContainer,
    goldChipFg = GoldBright,
    successBg = DarkSuccessContainer,
    successFg = DarkSuccessFg,
    warningBg = DarkWarningContainer,
    warningFg = DarkWarningFg,
    warningAccent = DarkWarningFg,
    errorBg = DarkErrorContainer,
    errorFg = DarkErrorFg,
    infoBg = DarkInfoContainer,
    infoFg = DarkInfoFg
)

val LocalAcademyColors = staticCompositionLocalOf { LightAcademyColors }
val LocalAcademySpacing = staticCompositionLocalOf { AcademySpacing() }

object AcademyTheme {
    val colors: AcademyExtendedColors
        @Composable get() = LocalAcademyColors.current

    val spacing: AcademySpacing
        @Composable get() = LocalAcademySpacing.current
}

@Composable
fun BirukTaekwondoTheme(
    language: AcademyLanguage = AcademyLanguage.EN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val textPack = AcademyTextPack.of(language)
    val context = androidx.compose.ui.platform.LocalContext.current
    val colorScheme = when {
        dynamicColor && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S -> {
            if (darkTheme) androidx.compose.material3.dynamicDarkColorScheme(context)
            else androidx.compose.material3.dynamicLightColorScheme(context)
        }
        darkTheme -> BirukDarkColorScheme
        else -> BirukLightColorScheme
    }
    val extendedColors = if (darkTheme) DarkAcademyColors else LightAcademyColors
    val activeTypography = if (language == AcademyLanguage.AM) AmharicTypography else Typography
    CompositionLocalProvider(
        LocalAcademyLanguage provides language,
        LocalAcademyText provides textPack,
        LocalAcademyColors provides extendedColors,
        LocalAcademySpacing provides AcademySpacing()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = activeTypography,
            shapes = BirukShapes,
            content = content
        )
    }
}

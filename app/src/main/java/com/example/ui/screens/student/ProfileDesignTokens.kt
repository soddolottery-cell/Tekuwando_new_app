package com.example.ui.screens.student

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Calm, disciplined, warm dojo design tokens dedicated to the Member Profile experience.
 * Single typeface family (Plus Jakarta Sans) with 3 weights (Normal, SemiBold, Bold)
 * and tabular figures for aligned numbers/dates/IDs.
 */
@Immutable
data class DojoProfileColors(
    val isDark: Boolean,
    val background: Color,
    val headerSurface: Color,
    val surface: Color,
    val surfaceContainerLow: Color,
    val surfaceContainerHigh: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val hairline: Color,
    val patternTint: Color,
    val goldHighlight: Color,
    val activeDot: Color,
    val warningBg: Color,
    val warningText: Color,
    val errorText: Color,
    val errorContainer: Color,
    val linkTint: Color,
    val buttonInk: Color
)

private val LightDojoProfileColors = DojoProfileColors(
    isDark = false,
    background = Color(0xFFFAF7F2),            // Warm paper
    headerSurface = Color(0xFFF3EFE6),         // Soft warm stone/washi
    surface = Color(0xFFFFFFFF),               // Crisp paper sheet
    surfaceContainerLow = Color(0xFFF4F0E8),   // M3 tonal group row container (slightly darker paper)
    surfaceContainerHigh = Color(0xFFECE6DA),  // Pressed / banner tonal layer
    inkPrimary = Color(0xFF0F172A),            // Deep ink navy
    inkSecondary = Color(0xFF334155),          // Slate ink
    inkMuted = Color(0xFF5B6678),              // Quiet muted ink (AA >= 4.5:1 on paper & tonal rows)
    hairline = Color(0xFFE6E0D6),              // Warm hairline divider
    patternTint = Color(0xFF0F172A).copy(alpha = 0.045f),
    goldHighlight = Color(0xFFC9A227),         // Muted traditional gold (sparingly)
    activeDot = Color(0xFF15803D),             // Calm forest green
    warningBg = Color(0xFFFFF4DE),             // Gentle warm amber tint
    warningText = Color(0xFF8A3D08),           // AA amber ink
    errorText = Color(0xFFB3261E),             // M3 semantic error red (AA on light paper)
    errorContainer = Color(0xFFFCE8E6),        // Quiet tonal error surface
    linkTint = Color(0xFF0F172A),
    buttonInk = Color(0xFFFFFFFF)
)

private val DarkDojoProfileColors = DojoProfileColors(
    isDark = true,
    background = Color(0xFF0B1220),            // Deep dojo ink
    headerSurface = Color(0xFF0F172A),         // Ink navy header
    surface = Color(0xFF131D31),               // Subtle elevated sheet
    surfaceContainerLow = Color(0xFF141E32),   // M3 tonal group row container on deep ink
    surfaceContainerHigh = Color(0xFF1D2942),  // Pressed / banner tonal layer
    inkPrimary = Color(0xFFF5F2EC),            // Warm off-white paper text
    inkSecondary = Color(0xFFCBD5E1),          // Soft slate light
    inkMuted = Color(0xFF94A3B8),              // Muted ink (AA on deep navy)
    hairline = Color(0xFF22304A),              // Quiet navy hairline
    patternTint = Color(0xFFF5F2EC).copy(alpha = 0.045f),
    goldHighlight = Color(0xFFD4B248),         // Warm muted gold
    activeDot = Color(0xFF34D399),             // Calm jade green
    warningBg = Color(0xFF2E220E),             // Deep warm amber tint
    warningText = Color(0xFFFBBF24),           // AA warm gold-amber
    errorText = Color(0xFFF2B8B5),             // M3 dark error tone (AA on deep ink)
    errorContainer = Color(0xFF3D1D1E),        // Quiet dark tonal error surface
    linkTint = Color(0xFFD4B248),
    buttonInk = Color(0xFF0F172A)
)

@Composable
internal fun rememberDojoProfileColors(): DojoProfileColors {
    return if (AcademyTheme.colors.isDark) DarkDojoProfileColors else LightDojoProfileColors
}

object DojoProfileSpacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val controlRadius: Dp = 12.dp
    val groupOuterRadius: Dp = 20.dp
    val groupInnerRadius: Dp = 6.dp
    val bannerRadius: Dp = 12.dp
    val dialogRadius: Dp = 28.dp
    val sheetRadius: Dp = 20.dp
}

/**
 * Single-family type scale (28 / 20 / 16 / 14 / 12) with 3 weights max (400 / 600 / 700).
 */
object DojoProfileType {
    val display: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    )
    val title: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    )
    val value: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    )
    val body: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    )
    val label: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
    val caption: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
}

@Immutable
internal data class DojoBeltAccent(
    val fill: Color,
    val border: Color,
    val accentText: Color,
    val ringColor: Color,
    val trackRemaining: Color
)

/**
 * Derives a calm, WCAG-safe accent palette from the member's actual Taekwondo belt rank,
 * with crisp high-contrast fallbacks for White Belt and Black Belt on both light & dark themes.
 */
internal fun resolveDojoBeltAccent(belt: String, isDark: Boolean): DojoBeltAccent {
    val lower = belt.lowercase(Locale.US)
    return when {
        "yellow" in lower && "green" !in lower -> DojoBeltAccent(
            fill = Color(0xFFD9A300),
            border = Color(0xFFA17800),
            accentText = if (isDark) Color(0xFFF3C64F) else Color(0xFF855F00),
            ringColor = Color(0xFFD9A300),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "green" in lower && "blue" !in lower -> DojoBeltAccent(
            fill = Color(0xFF1F7A4D),
            border = Color(0xFF145937),
            accentText = if (isDark) Color(0xFF54C08B) else Color(0xFF145937),
            ringColor = Color(0xFF1F7A4D),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "blue" in lower -> DojoBeltAccent(
            fill = Color(0xFF1D4ED8),
            border = Color(0xFF1E3A8A),
            accentText = if (isDark) Color(0xFF7CA7FF) else Color(0xFF1E3A8A),
            ringColor = Color(0xFF2563EB),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "red" in lower || "poom" in lower -> DojoBeltAccent(
            fill = Color(0xFFB91C1C),
            border = Color(0xFF7F1D1D),
            accentText = if (isDark) Color(0xFFF87171) else Color(0xFF991B1B),
            ringColor = Color(0xFFB91C1C),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "orange" in lower -> DojoBeltAccent(
            fill = Color(0xFFC2410C),
            border = Color(0xFF9A3412),
            accentText = if (isDark) Color(0xFFFB923C) else Color(0xFF9A3412),
            ringColor = Color(0xFFC2410C),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "purple" in lower -> DojoBeltAccent(
            fill = Color(0xFF6D28D9),
            border = Color(0xFF5B21B6),
            accentText = if (isDark) Color(0xFFA78BFA) else Color(0xFF5B21B6),
            ringColor = Color(0xFF6D28D9),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "brown" in lower -> DojoBeltAccent(
            fill = Color(0xFF78350F),
            border = Color(0xFF5A250A),
            accentText = if (isDark) Color(0xFFD69E6C) else Color(0xFF6B2F0E),
            ringColor = Color(0xFF92400E),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        "black" in lower || "dan" in lower -> DojoBeltAccent(
            fill = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A),
            border = Color(0xFFC9A227),
            accentText = if (isDark) Color(0xFFD4B248) else Color(0xFF0F172A),
            ringColor = Color(0xFFC9A227),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
        // White Belt (safe warm-graphite border & neutral high-contrast fallback)
        else -> DojoBeltAccent(
            fill = if (isDark) Color(0xFFF5F2EC) else Color(0xFFFFFFFF),
            border = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            accentText = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
            ringColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF64748B),
            trackRemaining = if (isDark) Color(0xFF23304A) else Color(0xFFE2DCD1)
        )
    }
}

internal data class FormattedJoinedDate(
    val display: String,
    val note: String? = null,
    val isFlagged: Boolean = false
)

internal fun parseIsoDate(raw: String): Calendar? {
    val clean = raw.trim().substringBefore('T').take(10)
    if (clean.length != 10) return null
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val date = parser.parse(clean) ?: return null
        Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }.getOrNull()
}

/**
 * Formats a member's Joined date and validates against future or malformed dates
 * so a future date is never silently shown as past tenure.
 */
internal fun formatJoinedDateValidated(raw: String, today: Calendar = Calendar.getInstance()): FormattedJoinedDate {
    if (raw.isBlank()) return FormattedJoinedDate(display = "Not recorded", isFlagged = false)
    val parsed = parseIsoDate(raw)
        ?: return FormattedJoinedDate(display = "Date needs review", note = raw.trim().take(24), isFlagged = true)

    val todayStart = (today.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    if (parsed.after(todayStart)) {
        val futureDate = SimpleDateFormat("MMM d, yyyy", Locale.US).format(parsed.time)
        return FormattedJoinedDate(
            display = "Date pending confirmation",
            note = "Recorded as $futureDate",
            isFlagged = true
        )
    }

    val monthYear = SimpleDateFormat("MMM yyyy", Locale.US).format(parsed.time)
    val totalMonths = ((todayStart.get(Calendar.YEAR) - parsed.get(Calendar.YEAR)) * 12) +
        (todayStart.get(Calendar.MONTH) - parsed.get(Calendar.MONTH)) -
        if (todayStart.get(Calendar.DAY_OF_MONTH) < parsed.get(Calendar.DAY_OF_MONTH)) 1 else 0

    val relative = when {
        totalMonths >= 24 -> "${totalMonths / 12} years"
        totalMonths >= 12 -> "1 year"
        totalMonths >= 2 -> "$totalMonths months"
        totalMonths == 1 -> "1 month"
        else -> {
            val days = ((todayStart.timeInMillis - parsed.timeInMillis) / 86_400_000L).toInt().coerceAtLeast(0)
            when (days) {
                0 -> "Today"
                1 -> "1 day"
                else -> "$days days"
            }
        }
    }
    return FormattedJoinedDate(display = "Member since $monthYear", note = relative, isFlagged = false)
}

/**
 * Formats date of birth as "Apr 4, 1997" with computed age ("29 yrs") when valid.
 */
internal fun formatBirthDateWithAge(raw: String, today: Calendar = Calendar.getInstance()): Pair<String, String?> {
    if (raw.isBlank()) return "Not provided" to null
    val parsed = parseIsoDate(raw) ?: return raw.trim() to null
    val formatted = SimpleDateFormat("MMM d, yyyy", Locale.US).format(parsed.time)
    val todayStart = (today.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (parsed.after(todayStart)) return formatted to null
    var age = todayStart.get(Calendar.YEAR) - parsed.get(Calendar.YEAR)
    val mDiff = todayStart.get(Calendar.MONTH) - parsed.get(Calendar.MONTH)
    if (mDiff < 0 || (mDiff == 0 && todayStart.get(Calendar.DAY_OF_MONTH) < parsed.get(Calendar.DAY_OF_MONTH))) {
        age--
    }
    val ageLabel = if (age in 1..120) "$age yrs" else null
    return formatted to ageLabel
}

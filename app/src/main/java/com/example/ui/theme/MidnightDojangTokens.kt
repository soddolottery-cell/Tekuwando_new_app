package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.screens.onboarding.rememberReduceMotion

/**
 * Midnight Dojang design tokens for Biruk Taekwondo Academy.
 * - Dark (primary showcase): Ink #0B1220, Surface-1 #111A2C, Surface-2 #18233A, Hairline #26324A,
 *   Gold #F2B84B (CTA/highlights), Gold-deep #C9A227 (decorative only),
 *   Text primary #F5F1E8 (16.6:1), Text secondary #B8C0CF (10.2:1).
 * - Light (optional warm paper): #FAF7F2 base with identical structure.
 */
@Immutable
data class MidnightPalette(
    val isDark: Boolean,
    val ink: Color,
    val surface1: Color,
    val surface2: Color,
    val hairline: Color,
    val gold: Color,
    val goldDeepDecorative: Color,
    val goldTextSafe: Color,
    val onGold: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chipContainer: Color,
    val chipContent: Color,
    val errorBg: Color,
    val errorFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val infoBg: Color,
    val infoFg: Color,
    val successBg: Color,
    val successFg: Color
) {
    companion object {
        val Dark = MidnightPalette(
            isDark = true,
            ink = Color(0xFF0B1220),
            surface1 = Color(0xFF111A2C),
            surface2 = Color(0xFF18233A),
            hairline = Color(0xFF26324A),
            gold = Color(0xFFF2B84B),
            goldDeepDecorative = Color(0xFFC9A227),
            goldTextSafe = Color(0xFFF2B84B),   // 10.46:1 on #0B1220
            onGold = Color(0xFF0B1220),         // 10.46:1 on #F2B84B
            textPrimary = Color(0xFFF5F1E8),    // 16.61:1 on #0B1220
            textSecondary = Color(0xFFB8C0CF),  // 10.23:1 on #0B1220
            chipContainer = Color(0xCC111A2C),
            chipContent = Color(0xFFF5F1E8),
            errorBg = Color(0xFF3A1A1D),
            errorFg = Color(0xFFF5B5B0),
            warningBg = Color(0xFF33260F),
            warningFg = Color(0xFFF5CB6C),
            infoBg = Color(0xFF16243D),
            infoFg = Color(0xFFA5C8F5),
            successBg = Color(0xFF112C22),
            successFg = Color(0xFF7BE0B0)
        )

        val Light = MidnightPalette(
            isDark = false,
            ink = Color(0xFFFAF7F2),
            surface1 = Color(0xFFF3EFE6),
            surface2 = Color(0xFFECE6DA),
            hairline = Color(0xFFE0D9CC),
            gold = Color(0xFF0F172A),           // Ink-navy primary CTA on warm paper
            goldDeepDecorative = Color(0xFFC9A227),
            goldTextSafe = Color(0xFF7A5A00),   // >= 4.5:1 on #FAF7F2
            onGold = Color(0xFFFAF7F2),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            chipContainer = Color(0xFFECE6DA),
            chipContent = Color(0xFF0F172A),
            errorBg = Color(0xFFFCE8E6),
            errorFg = Color(0xFFB3261E),
            warningBg = Color(0xFFFEF4E2),
            warningFg = Color(0xFF8A4B00),
            infoBg = Color(0xFFEBF2FA),
            infoFg = Color(0xFF1E3A5F),
            successBg = Color(0xFFE6F3EC),
            successFg = Color(0xFF14533D)
        )

        fun of(isDark: Boolean): MidnightPalette = if (isDark) Dark else Light
    }
}

object MidnightSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp

    val ctaHeight = 56.dp
    val fieldHeight = 56.dp
    val containerRadius = 18.dp
    val cardRadius = 16.dp
    val sheetRadius = 28.dp
    val minTouchTarget = 48.dp
    val ctaHaloBlur = 24.dp
}

object MidnightMotion {
    const val FAST_MS = 160
    const val STANDARD_MS = 280
    const val HEADLINE_STAGGER_MS = 40
    const val BELT_KNOT_MS = 300
    const val SPLASH_DRAW_MS = 780
    const val PARALLAX_FACTOR = 0.6f

    val StandardEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
}

@Composable
fun rememberMidnightPalette(forceDark: Boolean? = null): MidnightPalette {
    val isDark = forceDark ?: AcademyTheme.colors.isDark
    return remember(isDark) { MidnightPalette.of(isDark) }
}

/**
 * Returns true when system Reduce Motion / animator duration scale is disabled,
 * disabling parallax, radial glow, decorative textures, and halo blur.
 */
@Composable
fun rememberReducedEffects(): Boolean = rememberReduceMotion()

/**
 * Placeholder-safe coach metadata. Never invents Dan ranks or unverified achievements.
 * Replace these values with written, verified details provided by the academy owner.
 */
object CoachProfileDefaults {
    const val COACH_NAME = "Coach Biruk"
    const val COACH_TITLE = "Founder & Head Coach"
    val verifiedDanRank: String? = null // Supply verified Kukkiwon/WT Dan rank when confirmed
    const val SHORT_BIO =
        "Leading Biruk Taekwondo Academy with a focus on discipline, respect, and steady progression from white belt onward."
    const val WELCOME_NOTE =
        "Welcome to the academy. Train steadily, respect your partners, and reach out whenever you need guidance."
    const val TELEGRAM_URL = "https://t.me/BirukTaekwondoAcademyBot"

    /** Verified achievements list. Empty by default so nothing is ever fabricated. */
    val verifiedAchievements: List<String> = emptyList()
}

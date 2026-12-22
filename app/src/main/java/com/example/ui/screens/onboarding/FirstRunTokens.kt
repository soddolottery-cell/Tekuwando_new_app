package com.example.ui.screens.onboarding

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AcademyLanguage
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDarkBg
import com.example.ui.theme.InkSlateSecondary
import com.example.ui.theme.MutedGoldAccent
import com.example.ui.theme.SemanticErrorContainerDark
import com.example.ui.theme.SemanticErrorContainerLight
import com.example.ui.theme.SemanticErrorDark
import com.example.ui.theme.SemanticErrorLight
import com.example.ui.theme.WarmPaperBg
import com.example.ui.theme.WarmPaperContainerHigh
import com.example.ui.theme.WarmPaperHairline
import com.example.ui.theme.WarmPaperSurface

/**
 * Shared first-run visual tokens layered directly on top of the app's existing
 * Warm Paper / Ink Navy design system (never forks the app theme).
 *
 * Gold usage rules:
 * - [MutedGoldAccent] (#C9A227): DECORATIVE ONLY (vector strokes, weave accents, emblem rim)
 * - [GoldIndicator] (#A67C00): UI indicators >= 3:1 contrast against warm paper
 * - [GoldText] (#7A5A00): Text >= 4.5:1 contrast against warm paper
 */
@Immutable
data class FirstRunPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val hairline: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val primaryButtonBg: Color,
    val primaryButtonFg: Color,
    val secondaryButtonBg: Color,
    val secondaryButtonFg: Color,
    val goldDecorative: Color,
    val goldIndicator: Color,
    val goldText: Color,
    val errorBg: Color,
    val errorFg: Color,
    val infoBg: Color,
    val infoFg: Color,
    val successBg: Color,
    val successFg: Color
) {
    companion object {
        val GoldDecorative = MutedGoldAccent          // #C9A227 (decorative only)
        val GoldIndicatorLight = Color(0xFFA67C00)    // >= 3:1 on #FAF7F2
        val GoldTextLight = Color(0xFF7A5A00)         // >= 4.5:1 on #FAF7F2
        val GoldTextDark = Color(0xFFE0BF5A)          // >= 4.5:1 on #0B1220

        fun forTheme(isDark: Boolean): FirstRunPalette = if (isDark) {
            FirstRunPalette(
                isDark = true,
                background = InkNavyDarkBg,
                surface = Color(0xFF131C2E),
                surfaceHigh = Color(0xFF1C2740),
                hairline = Color(0xFF283550),
                onSurface = WarmPaperBg,
                onSurfaceMuted = Color(0xFFB5BFCE),
                primaryButtonBg = WarmPaperBg,
                primaryButtonFg = InkNavy,
                secondaryButtonBg = Color(0xFF1C2740),
                secondaryButtonFg = WarmPaperBg,
                goldDecorative = GoldDecorative,
                goldIndicator = GoldTextDark,
                goldText = GoldTextDark,
                errorBg = SemanticErrorContainerDark,
                errorFg = SemanticErrorDark,
                infoBg = Color(0xFF1A2942),
                infoFg = Color(0xFF93C5FD),
                successBg = Color(0xFF112C22),
                successFg = Color(0xFF6EE7B7)
            )
        } else {
            FirstRunPalette(
                isDark = false,
                background = WarmPaperBg,
                surface = WarmPaperSurface,
                surfaceHigh = WarmPaperContainerHigh,
                hairline = WarmPaperHairline,
                onSurface = InkNavy,
                onSurfaceMuted = InkMuted,
                primaryButtonBg = InkNavy,
                primaryButtonFg = WarmPaperBg,
                secondaryButtonBg = WarmPaperSurface,
                secondaryButtonFg = InkNavy,
                goldDecorative = GoldDecorative,
                goldIndicator = GoldIndicatorLight,
                goldText = GoldTextLight,
                errorBg = SemanticErrorContainerLight,
                errorFg = SemanticErrorLight,
                infoBg = Color(0xFFEBF2FA),
                infoFg = InkSlateSecondary,
                successBg = Color(0xFFE6F3EC),
                successFg = Color(0xFF14533D)
            )
        }
    }
}

object FirstRunSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp

    val controlRadius = 12.dp
    val containerRadius = 20.dp
    val sheetRadius = 28.dp
    val buttonHeight = 56.dp
    val fieldHeight = 56.dp
    val minTouchTarget = 48.dp
}

/**
 * Motion constants aligned with Material 3 emphasized curves.
 * All motion respects system animator duration scale (Reduce Motion).
 */
object FirstRunMotion {
    const val FAST_MS = 180
    const val STANDARD_MS = 280
    const val PANEL_ENTER_MS = 340
    const val BELT_TIE_ONCE_MS = 600
    const val SPLASH_DRAW_MS = 850
    const val PARALLAX_FACTOR = 0.6f

    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val StandardEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun durationOrInstant(durationMs: Int, reduceMotion: Boolean): Int =
        if (reduceMotion) 0 else durationMs

    fun <T> standardTween(reduceMotion: Boolean, durationMs: Int = STANDARD_MS) =
        tween<T>(durationMillis = durationOrInstant(durationMs, reduceMotion), easing = StandardEasing)
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReduceMotionEnabled(context) }
}

fun isReduceMotionEnabled(context: Context): Boolean {
    return runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale <= 0f
    }.getOrDefault(false)
}

@Immutable
data class FirstRunCopy(
    val brandName: String,
    val slide1Headline: String,
    val slide1Body: String,
    val slide2Headline: String,
    val slide2Body: String,
    val slide3Headline: String,
    val slide3Body: String,
    val sampleLabel: String,
    val sampleFeeTitle: String,
    val sampleFeeStatus: String,
    val sampleFeeAmount: String,
    val sampleNoticeTitle: String,
    val sampleNoticeBody: String,
    val skip: String,
    val next: String,
    val signIn: String,
    val joinAcademy: String,
    val welcomeBack: String,
    val loginSubtitle: String,
    val identifierLabel: String,
    val passwordLabel: String,
    val showPasswordDesc: String,
    val hidePasswordDesc: String,
    val keepSignedIn: String,
    val forgotPassword: String,
    val signingIn: String,
    val newHereDivider: String,
    val needHelp: String,
    val termsLabel: String,
    val privacyLabel: String,
    val languageTitle: String,
    val languageChangedFormat: String,
    val offlineBanner: String,
    val retry: String,
    val errEmptyIdentifier: String,
    val errInvalidEmail: String,
    val errInvalidStudentId: String,
    val errEmptyPassword: String,
    val errInvalidCredentials: String,
    val errPendingApproval: String,
    val errInactiveAccount: String,
    val errLockedOut: String,
    val errOffline: String,
    val errServer: String,
    val supportTitle: String,
    val supportFaqTitle: String,
    val supportFaqBody: String,
    val supportCallTitle: String,
    val supportTelegramTitle: String,
    val supportEmailTitle: String,
    val biometricAction: String,
    val pageAnnouncementFormat: String
) {
    companion object {
        /**
         * Localization note:
         * - English (EN) is finalized product copy.
         * - Amharic (AM) and Afaan Oromoo (OM) strings are draft translations
         *   and should be reviewed by a native-speaking Taekwondo coach/editor before launch.
         */
        fun of(language: AcademyLanguage): FirstRunCopy = when (language) {
            AcademyLanguage.EN -> FirstRunCopy(
                brandName = "Biruk Taekwondo Academy",
                slide1Headline = "Welcome to Biruk",
                slide1Body = "Your dojang, in your pocket. Classes, belts and fees in one place.",
                slide2Headline = "See every step to black belt",
                slide2Body = "Track attendance, exams and your next promotion.",
                slide3Headline = "Never miss a class or a fee",
                slide3Body = "Get coach updates, pay your monthly fee and keep your receipts.",
                sampleLabel = "Sample",
                sampleFeeTitle = "Tahsas fee",
                sampleFeeStatus = "Paid",
                sampleFeeAmount = "200 ETB",
                sampleNoticeTitle = "Coach notice",
                sampleNoticeBody = "Evening sparring moved to 5:30 PM on Thursday.",
                skip = "Skip",
                next = "Next",
                signIn = "Sign in",
                joinAcademy = "Join the academy",
                welcomeBack = "Welcome back",
                loginSubtitle = "Sign in with your ID, phone or email.",
                identifierLabel = "ID, phone or email",
                passwordLabel = "Password",
                showPasswordDesc = "Show password",
                hidePasswordDesc = "Hide password",
                keepSignedIn = "Keep me signed in",
                forgotPassword = "Forgot password?",
                signingIn = "Signing in…",
                newHereDivider = "New here?",
                needHelp = "Need help?",
                termsLabel = "Terms",
                privacyLabel = "Privacy",
                languageTitle = "Language",
                languageChangedFormat = "Language changed to %s",
                offlineBanner = "You're offline. Check your connection to sign in.",
                retry = "Retry",
                errEmptyIdentifier = "Enter your student ID, phone number or email.",
                errInvalidEmail = "Enter a valid email address.",
                errInvalidStudentId = "Enter a valid student ID or phone number.",
                errEmptyPassword = "Enter your password.",
                errInvalidCredentials = "Those details don't match our records. Check and try again.",
                errPendingApproval = "Your registration is waiting for academy approval.",
                errInactiveAccount = "This account is inactive. Contact the dojang office.",
                errLockedOut = "Too many attempts. Wait 5 minutes before trying again.",
                errOffline = "You're offline. Reconnect to the internet and retry.",
                errServer = "Couldn't reach the academy service. Try again shortly.",
                supportTitle = "Help & support",
                supportFaqTitle = "Can't sign in?",
                supportFaqBody = "Students can use their 6-digit ID or registered phone number. New applicants must wait for approval.",
                supportCallTitle = "Call dojang office",
                supportTelegramTitle = "Telegram support",
                supportEmailTitle = "Email academy",
                biometricAction = "Use fingerprint",
                pageAnnouncementFormat = "Page %d of 3"
            )

            // REVIEW NEEDED: Amharic copy requires native-speaker sign-off.
            AcademyLanguage.AM -> FirstRunCopy(
                brandName = "ብሩክ ቴኳንዶ አካዳሚ",
                slide1Headline = "እንኳን ወደ ብሩክ በደህና መጡ",
                slide1Body = "ዶጃንግዎ በኪስዎ። ክፍሎች፣ ቀበቶዎች እና ክፍያዎች በአንድ ቦታ።",
                slide2Headline = "ወደ ጥቁር ቀበቶ የሚወስደውን እያንዳንዱን እርምጃ ይዩ",
                slide2Body = "ክትትልን፣ ፈተናዎችን እና ቀጣዩን እድገትዎን ይከታተሉ።",
                slide3Headline = "ክፍል ወይም ክፍያ አያምልጥዎ",
                slide3Body = "የአሰልጣኝ መረጃ ያግኙ፣ ወርሃዊ ክፍያ ይክፈሉ እና ደረሰኞችዎን ያስቀምጡ።",
                sampleLabel = "ምሳሌ",
                sampleFeeTitle = "የታህሳስ ክፍያ",
                sampleFeeStatus = "ተከፍሏል",
                sampleFeeAmount = "200 ብር",
                sampleNoticeTitle = "የአሰልጣኝ ማስታወቂያ",
                sampleNoticeBody = "የሐሙስ ምሽት ልምምድ ወደ 11:30 ተሸጋግሯል።",
                skip = "ዝለል",
                next = "ቀጣይ",
                signIn = "ግባ",
                joinAcademy = "አካዳሚውን ይቀላቀሉ",
                welcomeBack = "እንኳን ደህና መጡ",
                loginSubtitle = "በመታወቂያ፣ በስልክ ወይም በኢሜይል ይግቡ።",
                identifierLabel = "መታወቂያ፣ ስልክ ወይም ኢሜይል",
                passwordLabel = "የይለፍ ቃል",
                showPasswordDesc = "የይለፍ ቃል አሳይ",
                hidePasswordDesc = "የይለፍ ቃል ደብቅ",
                keepSignedIn = "እንደገባሁ አቆየኝ",
                forgotPassword = "የይለፍ ቃል ረስተዋል?",
                signingIn = "በመግባት ላይ…",
                newHereDivider = "አዲስ ነዎት?",
                needHelp = "እገዛ ይፈልጋሉ?",
                termsLabel = "ውሎች",
                privacyLabel = "ግላዊነት",
                languageTitle = "ቋንቋ",
                languageChangedFormat = "ቋንቋ ወደ %s ተቀይሯል",
                offlineBanner = "ከመስመር ውጭ ነዎት። ለመግባት ኢንተርኔት ያገናኙ።",
                retry = "እንደገና ሞክር",
                errEmptyIdentifier = "የተማሪ መታወቂያ፣ ስልክ ወይም ኢሜይል ያስገቡ።",
                errInvalidEmail = "ትክክለኛ የኢሜይል አድራሻ ያስገቡ።",
                errInvalidStudentId = "ትክክለኛ መታወቂያ ወይም ስልክ ቁጥር ያስገቡ።",
                errEmptyPassword = "የይለፍ ቃልዎን ያስገቡ።",
                errInvalidCredentials = "ያስገቡት መረጃ አልተዛመደም። እባክዎ ያረጋግጡና እንደገና ይሞክሩ።",
                errPendingApproval = "ምዝገባዎ የአካዳሚውን ማረጋገጫ እየጠበቀ ነው።",
                errInactiveAccount = "ይህ መለያ አልተንቀሳቀሰም። የዶጃንግ ቢሮን ያነጋግሩ።",
                errLockedOut = "ብዙ ሙከራዎች ተደርገዋል። እባክዎ 5 ደቂቃ ጠብቀው ይሞክሩ።",
                errOffline = "ከመስመር ውጭ ነዎት። ኢንተርኔት አገናኝተው ይሞክሩ።",
                errServer = "የአካዳሚውን አገልግሎት ማግኘት አልተቻለም። ትንሽ ቆይተው ይሞክሩ።",
                supportTitle = "እገዛ እና ድጋፍ",
                supportFaqTitle = "መግባት አልቻሉም?",
                supportFaqBody = "ተማሪዎች ባለ 6 አሃዝ መታወቂያ ወይም የተመዘገበ ስልክ መጠቀም ይችላሉ።",
                supportCallTitle = "ወደ ቢሮ ይደውሉ",
                supportTelegramTitle = "የቴሌግራም ድጋፍ",
                supportEmailTitle = "ኢሜይል ይላኩ",
                biometricAction = "የጣት አሻራ ይጠቀሙ",
                pageAnnouncementFormat = "ገጽ %d ከ 3"
            )

            // REVIEW NEEDED: Afaan Oromoo copy requires native-speaker sign-off.
            AcademyLanguage.OM -> FirstRunCopy(
                brandName = "Akkaadaamii Teekwaandoo Biruuk",
                slide1Headline = "Baga gara Biruuk nagaan dhuftan",
                slide1Body = "Doojaangii keessan kiisii keessatti. Kutaalee, qabattoofi kaffaltiin bakka tokkootti.",
                slide2Headline = "Tarkaanfii gara qabattoo gurraachaa hunda ilaalaa",
                slide2Body = "Hordoffii, qormaatafi guddina itti aanu hordofaa.",
                slide3Headline = "Kutaa yookaan kaffaltii hin dhabinaa",
                slide3Body = "Beeksisa leenjisaa argadhaa, kaffaltii ji'aa kaffalaa, nagahee keessan eeggadhaa.",
                sampleLabel = "Fakkeenya",
                sampleFeeTitle = "Kaffaltii Muddee",
                sampleFeeStatus = "Kaffalame",
                sampleFeeAmount = "200 ETB",
                sampleNoticeTitle = "Beeksisa leenjisaa",
                sampleNoticeBody = "Shaakalli galgalaa Kamisa gara 5:30 PMtti jijjiirameera.",
                skip = "Irra darbi",
                next = "Itti fufi",
                signIn = "Seeni",
                joinAcademy = "Akkaadaamiitti makami",
                welcomeBack = "Baga nagaan dhuftan",
                loginSubtitle = "Eenyummaa, bilbila yookaan imeelii keessaniin seenaa.",
                identifierLabel = "Eenyummaa, bilbila yookaan imeelii",
                passwordLabel = "Jecha icciitii",
                showPasswordDesc = "Jecha icciitii agarsiisi",
                hidePasswordDesc = "Jecha icciitii dhoksi",
                keepSignedIn = "Akka seenetti na tursi",
                forgotPassword = "Jecha icciitii dagattanii?",
                signingIn = "Seenaa jira…",
                newHereDivider = "Haaraadhaa?",
                needHelp = "Gargaarsa barbaadduu?",
                termsLabel = "Haalawwan",
                privacyLabel = "Mateenya",
                languageTitle = "Afaan",
                languageChangedFormat = "Afaan gara %stti jijjiirameera",
                offlineBanner = "Toora alaa jirtu. Seenuuf interneetii walqabsiisaa.",
                retry = "Irra deebi'ii yaali",
                errEmptyIdentifier = "Eenyummaa barataa, bilbila yookaan imeelii galchaa.",
                errInvalidEmail = "Imeelii sirrii galchaa.",
                errInvalidStudentId = "Eenyummaa yookaan lakkoofsa bilbilaa sirrii galchaa.",
                errEmptyPassword = "Jecha icciitii keessan galchaa.",
                errInvalidCredentials = "Odeeffannoon galchitan wal hin simu. Mirkaneessaa irra deebi'aa yaalaa.",
                errPendingApproval = "Galmeen keessan mirkaneessa akkaadaamii eegaa jira.",
                errInactiveAccount = "Herregni kun hojiirra hin jiru. Waajjira doojaangii qunnamaa.",
                errLockedOut = "Yaalii baay'ee. Irra deebi'uun dura daqiiqaa 5 eegaa.",
                errOffline = "Toora alaa jirtu. Interneetii walqabsiisaatii yaalaa.",
                errServer = "Tajaajila akkaadaamii argachuu hin dandeenye. Irra deebi'aa yaalaa.",
                supportTitle = "Gargaarsaafi deeggarsa",
                supportFaqTitle = "Seenuu dadhabdanii?",
                supportFaqBody = "Barattoonni lakkoofsa ID dijiitii 6 yookaan bilbila galmaa'een seenuu danda'u.",
                supportCallTitle = "Waajjira bilbili",
                supportTelegramTitle = "Deeggarsa Telegraamaa",
                supportEmailTitle = "Imeelii ergi",
                biometricAction = "Ashaaraa qubaa fayyadami",
                pageAnnouncementFormat = "Fuula %d / 3"
            )
        }
    }
}

package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AcademyLanguage(val code: String, val nativeLabel: String, val shortLabel: String) {
    EN("en", "English", "EN"),
    AM("am", "አማርኛ", "አማ"),
    OM("om", "Afaan Oromoo", "OM");

    fun next(): AcademyLanguage = when (this) {
        EN -> AM
        AM -> OM
        OM -> EN
    }

    companion object {
        fun fromCode(code: String?): AcademyLanguage {
            val normalized = code?.trim()?.lowercase().orEmpty()
            return when {
                normalized.startsWith("am") -> AM
                normalized.startsWith("om") || normalized.startsWith("or") || normalized.contains("orom") -> OM
                else -> EN
            }
        }
    }
}

enum class AcademyThemeMode(
    val code: String,
    val labelEn: String,
    val labelAm: String,
    val labelOm: String
) {
    SYSTEM("system", "System", "ሲስተም", "Sirna"),
    LIGHT("light", "Light", "ብርሃን", "Ifa"),
    DARK("dark", "Dark", "ጨለማ", "Dukkana");

    fun label(language: AcademyLanguage): String = when (language) {
        AcademyLanguage.AM -> labelAm
        AcademyLanguage.OM -> labelOm
        AcademyLanguage.EN -> labelEn
    }

    companion object {
        fun fromCode(code: String?): AcademyThemeMode {
            return when (code?.trim()?.lowercase()) {
                "light" -> LIGHT
                "dark" -> DARK
                else -> SYSTEM
            }
        }
    }
}

data class AcademyTextPack(
    val language: AcademyLanguage,
    val academyTitle: String,
    val tagline: String,
    val navHome: String,
    val navTraining: String,
    val navProgress: String,
    val navPayments: String,
    val navAttendance: String,
    val navFees: String,
    val navExams: String,
    val navProfile: String,
    val navDashboard: String,
    val navStudents: String,
    val navRegister: String,
    val navSettings: String,
    val welcomeBack: String,
    val signInTitle: String,
    val signInAction: String,
    val studentRegistration: String,
    val forgotPassword: String,
    val monthlyFee: String,
    val attendance: String,
    val beltRank: String,
    val onlineExams: String,
    val examResults: String,
    val trainingSchedule: String,
    val learningCentre: String,
    val parentPortal: String,
    val certificates: String,
    val announcements: String,
    val notifications: String,
    val achievements: String,
    val profileTitle: String,
    val accountSettings: String,
    val ethiopianCalendar: String,
    val languageLabel: String,
    val appearanceTitle: String,
    val appearanceSubtitle: String,
    val signOut: String,
    val paidAlreadyMessage: String,
    val skip: String,
    val next: String,
    val getStarted: String,
    val quickShortcutsTitle: String,
    val quickActionsTitle: String,
    val financeApprovalsTitle: String,
    val recentActivitiesTitle: String,
    val recentStudentsTitle: String,
    val academyOperationsTitle: String,
    val analyticsTitle: String,
    val payFee: String,
    val details: String,
    val markAllRead: String,
    val markRead: String,
    val changePasswordLabel: String,
    val supportTitle: String,
    val helpCentre: String,
    val privacyPolicy: String,
    val termsConditions: String,
    val onlineStatus: String,
    val offlineStatus: String,
    val offlineBannerTitle: String,
    val offlineBannerSubtitle: String,
    val retryLabel: String
) {
    companion object {
        fun of(language: AcademyLanguage): AcademyTextPack = when (language) {
            AcademyLanguage.AM -> AcademyTextPack(
                language = AcademyLanguage.AM,
                academyTitle = "ብሩክ ቴኳንዶ አካዳሚ",
                tagline = "ዲሲፕሊን • ክብር • ልቀት",
                navHome = "መነሻ",
                navTraining = "ልምምድ",
                navProgress = "እድገት",
                navPayments = "ክፍያዎች",
                navAttendance = "ክትትል",
                navFees = "ክፍያ",
                navExams = "ፈተናዎች",
                navProfile = "መገለጫ",
                navDashboard = "ዳሽቦርድ",
                navStudents = "ተማሪዎች",
                navRegister = "ምዝገባ",
                navSettings = "ቅንብሮች",
                welcomeBack = "እንኳን ደህና መጡ",
                signInTitle = "ወደ መለያዎ ይግቡ",
                signInAction = "ግባ",
                studentRegistration = "አዲስ ተማሪ ምዝገባ",
                forgotPassword = "የይለፍ ቃል ረስተዋል?",
                monthlyFee = "ወርሃዊ ክፍያ",
                attendance = "የክፍል ክትትል",
                beltRank = "የቀበቶ ደረጃ",
                onlineExams = "የመስመር ላይ ፈተናዎች",
                examResults = "የፈተና ውጤቶች",
                trainingSchedule = "የልምምድ መርሃ ግብር",
                learningCentre = "የመማሪያ ማዕከል",
                parentPortal = "የወላጅ ፖርታል",
                certificates = "ሰርተፊኬቶች",
                announcements = "ማስታወቂያዎች",
                notifications = "ማሳወቂያዎች",
                achievements = "ስኬቶች እና ሰርተፊኬቶች",
                profileTitle = "የተማሪ መገለጫ",
                accountSettings = "የመለያ ቅንብሮች",
                ethiopianCalendar = "የኢትዮጵያ ቀን መቁጠሪያ",
                languageLabel = "ቋንቋ",
                appearanceTitle = "ገጽታ (Theme)",
                appearanceSubtitle = "ብርሃን፣ ጨለማ ወይም የስልኩን ምርጫ ይምረጡ",
                signOut = "ውጣ",
                paidAlreadyMessage = "የዚህን ወር ክፍያ ከፍለዋል።",
                skip = "ዝለል",
                next = "ቀጣይ",
                getStarted = "ጀምር",
                quickShortcutsTitle = "ፈጣን አቋራጮች",
                quickActionsTitle = "ፈጣን እርምጃዎች",
                financeApprovalsTitle = "ፋይናንስ እና ማረጋገጫዎች",
                recentActivitiesTitle = "የቅርብ ጊዜ እንቅስቃሴዎች",
                recentStudentsTitle = "የቅርብ ጊዜ ተማሪዎች",
                academyOperationsTitle = "የአካዳሚ ስራዎች",
                analyticsTitle = "ትንታኔ እና ስርጭት",
                payFee = "ክፍያ ፈጽም",
                details = "ዝርዝር",
                markAllRead = "ሁሉንም የተነበበ አድርግ",
                markRead = "ተነቧል",
                changePasswordLabel = "የይለፍ ቃል ቀይር",
                supportTitle = "የአካዳሚ ድጋፍ",
                helpCentre = "የእገዛ ማዕከል",
                privacyPolicy = "የግላዊነት ፖሊሲ",
                termsConditions = "ውሎች እና ሁኔታዎች",
                onlineStatus = "መስመር ላይ",
                offlineStatus = "ከመስመር ውጭ",
                offlineBannerTitle = "ከመስመር ውጭ ሁኔታ",
                offlineBannerSubtitle = "የተቀመጡ መረጃዎች እየታዩ ነው። ለማዘመን ኢንተርኔት ያገናኙ።",
                retryLabel = "እንደገና ሞክር"
            )
            AcademyLanguage.OM -> AcademyTextPack(
                language = AcademyLanguage.OM,
                academyTitle = "AKKAADAAMII TEEKWAANDOO BIRUUK",
                tagline = "Naamusa • Kabaja • Cimaa",
                navHome = "Mana",
                navTraining = "Leenjii",
                navProgress = "Guddina",
                navPayments = "Kaffaltii",
                navAttendance = "Hordoffii",
                navFees = "Kaffaltii",
                navExams = "Qormaata",
                navProfile = "Eenyummaa",
                navDashboard = "Daashboordii",
                navStudents = "Barattoota",
                navRegister = "Galmee",
                navSettings = "Qindaa'ina",
                welcomeBack = "Baga Nagaan Dhuftan",
                signInTitle = "Gara Herrega Keessanii Seenaa",
                signInAction = "Seeni",
                studentRegistration = "Galmee Barataa Haaraa",
                forgotPassword = "Jecha icciitii dagattanii?",
                monthlyFee = "Kaffaltii Ji'aa",
                attendance = "Hordoffii Kutaa",
                beltRank = "Sadarkaa Qabattoo",
                onlineExams = "Qormaata Toora Interneetii",
                examResults = "Bu'aa Qormaataa",
                trainingSchedule = "Sagantaa Leenjii",
                learningCentre = "Wiirtuu Barumsaa",
                parentPortal = "Poortaalii Maatii",
                certificates = "Waraqaa Ragaa",
                announcements = "Beeksisawwan",
                notifications = "Yaadachiisawwan",
                achievements = "Milkaa'inaafi Waraqaa Ragaa",
                profileTitle = "Eenyummaa Barataa",
                accountSettings = "Qindaa'ina Herregaafi Deeggarsa",
                ethiopianCalendar = "Kalaandarii Itoophiyaa",
                languageLabel = "Afaan",
                appearanceTitle = "Bifa Mul'ataa",
                appearanceSubtitle = "Sirna, Ifa yookaan Dukkana filadhu",
                signOut = "Ba'i",
                paidAlreadyMessage = "Kaffaltii ji'a kanaa kaffaltaniittu.",
                skip = "Irra Darbi",
                next = "Itti Fufi",
                getStarted = "Jalqabi",
                quickShortcutsTitle = "Daandii Saffisaa",
                quickActionsTitle = "Tarkaanfii Saffisaa",
                financeApprovalsTitle = "Faayinaansiifi Mirkaneessa",
                recentActivitiesTitle = "Sochiiwwan Dhihoo",
                recentStudentsTitle = "Barattoota Dhihoo",
                academyOperationsTitle = "Hojii Akkaadaamii",
                analyticsTitle = "Xiinxalaafi Raabsa",
                payFee = "Kaffaltii Raawwadhu",
                details = "Bal'ina",
                markAllRead = "Hunda Dubbifame Jedhi",
                markRead = "Dubbifame",
                changePasswordLabel = "Jecha Icciitii Jijjiiri",
                supportTitle = "Deeggarsa Akkaadaamii",
                helpCentre = "Wiirtuu Gargaarsaa",
                privacyPolicy = "Imaammata Mateenyaa",
                termsConditions = "Haalawwan Tajaajilaa",
                onlineStatus = "Toora Irra",
                offlineStatus = "Toora Alaa",
                offlineBannerTitle = "Haala Toora Alaa",
                offlineBannerSubtitle = "Odeeffannoo kuufame agarsiisaa jira. Haaromsuuf interneetii walqabsiisaa.",
                retryLabel = "Irra Deebi'ii Yaali"
            )
            AcademyLanguage.EN -> AcademyTextPack(
                language = AcademyLanguage.EN,
                academyTitle = "BIRUK TAEKWONDO ACADEMY",
                tagline = "Discipline • Honor • Excellence",
                navHome = "Home",
                navTraining = "Training",
                navProgress = "Progress",
                navPayments = "Payments",
                navAttendance = "Attendance",
                navFees = "Fees",
                navExams = "Exams",
                navProfile = "Profile",
                navDashboard = "Dashboard",
                navStudents = "Students",
                navRegister = "Register",
                navSettings = "Settings",
                welcomeBack = "Welcome",
                signInTitle = "Sign In to Your Account",
                signInAction = "Sign In",
                studentRegistration = "New Student Registration",
                forgotPassword = "Forgot password?",
                monthlyFee = "Monthly Fee",
                attendance = "Attendance",
                beltRank = "Belt Rank",
                onlineExams = "Online Exams",
                examResults = "Exam Results",
                trainingSchedule = "Training Timetable",
                learningCentre = "Learning Centre",
                parentPortal = "Parent Portal",
                certificates = "Certificates",
                announcements = "Announcements",
                notifications = "Notifications",
                achievements = "Achievements & Certificates",
                profileTitle = "My Profile",
                accountSettings = "Account Settings & Support",
                ethiopianCalendar = "Ethiopian Calendar",
                languageLabel = "Language",
                appearanceTitle = "Appearance",
                appearanceSubtitle = "Choose System, Light, or Dark theme",
                signOut = "Sign Out",
                paidAlreadyMessage = "You have already paid for this month.",
                skip = "Skip",
                next = "Next",
                getStarted = "Get Started",
                quickShortcutsTitle = "Quick Shortcuts",
                quickActionsTitle = "Quick Actions",
                financeApprovalsTitle = "Finance & Approvals",
                recentActivitiesTitle = "Recent Activities",
                recentStudentsTitle = "Recent Students",
                academyOperationsTitle = "Academy Operations",
                analyticsTitle = "Gender & Belt Distribution",
                payFee = "Pay Fee",
                details = "Details",
                markAllRead = "Mark All Read",
                markRead = "Mark Read",
                changePasswordLabel = "Change Password",
                supportTitle = "Academy Support",
                helpCentre = "Help Centre",
                privacyPolicy = "Privacy Policy",
                termsConditions = "Terms & Conditions",
                onlineStatus = "Online",
                offlineStatus = "Offline",
                offlineBannerTitle = "Offline Mode",
                offlineBannerSubtitle = "Showing saved academy records. Connect to sync live updates.",
                retryLabel = "Try Again"
            )
        }
    }
}

val LocalAcademyLanguage = staticCompositionLocalOf { AcademyLanguage.EN }
val LocalAcademyText = staticCompositionLocalOf { AcademyTextPack.of(AcademyLanguage.EN) }

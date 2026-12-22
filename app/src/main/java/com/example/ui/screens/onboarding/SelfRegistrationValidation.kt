package com.example.ui.screens.onboarding

import android.content.Context
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure validation, formatting, and draft persistence utilities for the 4-step
 * Student Self-Registration wizard. Never logs personal data.
 */
object SelfRegistrationValidation {

    /**
     * Normalizes raw phone input (including pasted 09..., 07..., +2519..., 2517...)
     * into up to 9 local digits starting with 9 or 7.
     */
    fun normalizeEthiopianLocalDigits(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        val stripped = when {
            digitsOnly.startsWith("251") && digitsOnly.length > 9 -> digitsOnly.removePrefix("251")
            digitsOnly.startsWith("00251") && digitsOnly.length > 10 -> digitsOnly.removePrefix("00251")
            digitsOnly.startsWith("0") && digitsOnly.length >= 2 -> digitsOnly.removePrefix("0")
            else -> digitsOnly
        }
        return stripped.take(9)
    }

    /** Formats up to 9 digits as "9XX XXX XXX". */
    fun formatEthiopianLocalDisplay(digits: String): String {
        val clean = digits.filter { it.isDigit() }.take(9)
        return buildString {
            clean.forEachIndexed { idx, ch ->
                if (idx == 3 || idx == 6) append(' ')
                append(ch)
            }
        }
    }

    /** Returns true if normalized digits are a valid 9-digit Ethiopian mobile starting with 9 or 7. */
    fun isValidEthiopianLocalPhone(digits: String): Boolean {
        return digits.length == 9 && (digits.startsWith('9') || digits.startsWith('7'))
    }

    /** Converts normalized 9 local digits to E.164 (+2519XXXXXXXX). */
    fun toE164(digits: String): String {
        val clean = normalizeEthiopianLocalDigits(digits)
        return if (clean.isEmpty()) "" else "+251$clean"
    }

    /** Auto-capitalizes Latin words while preserving Amharic / Ge'ez characters safely. */
    fun capitalizeWords(raw: String): String {
        if (raw.isEmpty()) return raw
        val result = StringBuilder(raw.length)
        var capNext = true
        for (ch in raw) {
            if (ch.isWhitespace() || ch == '-' || ch == '\'') {
                result.append(ch)
                capNext = true
            } else if (capNext && ch.code < 128 && ch.isLowerCase()) {
                result.append(ch.uppercaseChar())
                capNext = false
            } else {
                result.append(ch)
                capNext = false
            }
        }
        return result.toString()
    }

    /** Computes age in whole years from ISO yyyy-MM-dd anchored to Addis Ababa timezone. Returns null if invalid or in the future. */
    fun computeAgeYears(isoDate: String, nowMillis: Long = System.currentTimeMillis()): Int? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31 || y < 1900) return null

        val tz = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val birth = Calendar.getInstance(tz).apply {
            isLenient = false
            clear()
            set(y, m - 1, d, 0, 0, 0)
        }
        val birthOk = runCatching { birth.timeInMillis }.isSuccess
        if (!birthOk) return null

        val today = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        if (birth.after(today)) return null

        var age = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        val monthDiff = today.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
        if (monthDiff < 0 || (monthDiff == 0 && today.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH))) {
            age--
        }
        return if (age in 0..120) age else null
    }

    fun isFutureIsoDate(isoDate: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return false
        val y = parts[0].toIntOrNull() ?: return false
        val m = parts[1].toIntOrNull() ?: return false
        val d = parts[2].toIntOrNull() ?: return false
        val tz = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val today = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }
        val candidate = Calendar.getInstance(tz).apply {
            isLenient = false
            clear()
            set(y, m - 1, d, 0, 0, 0)
        }
        return runCatching { candidate.after(today) }.getOrDefault(false)
    }

    fun formatIsoDate(year: Int, month1Based: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, day)

    fun parseIsoToUtcMillis(isoDate: String): Long? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return runCatching {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                isLenient = false
                clear()
                set(y, m - 1, d, 12, 0, 0)
            }.timeInMillis
        }.getOrNull()
    }

    fun utcMillisToIso(millis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
        return formatIsoDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun isValidWeightKg(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        val parsed = trimmed.toDoubleOrNull() ?: return false
        return parsed in 6.0..250.0
    }

    fun buildInitials(firstName: String, fatherName: String): String {
        val first = firstName.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        val father = fatherName.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        return (first + father).ifBlank { "BT" }
    }
}

/**
 * Lightweight local draft store backed by SharedPreferences (no personal data logged).
 */
interface RegistrationDraftStore {
    fun save(state: StudentSelfRegisterUiState)
    fun load(): StudentSelfRegisterUiState?
    fun clear()
}

class SharedPrefsRegistrationDraftStore(context: Context) : RegistrationDraftStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun save(state: StudentSelfRegisterUiState) {
        val json = JSONObject().apply {
            put("currentStep", state.currentStep)
            put("photoUri", state.photoUri)
            put("firstName", state.firstName)
            put("fatherName", state.fatherName)
            put("grandfatherName", state.grandfatherName)
            put("dateOfBirth", state.dateOfBirth)
            put("useEthiopianCalendar", state.useEthiopianCalendar)
            put("gender", state.gender)
            put("phoneDigits", state.phoneDigits)
            put("address", state.address)
            put("emergencyContact", state.emergencyContact)
            put("emergencyRelationship", state.emergencyRelationship)
            put("emergencyPhoneDigits", state.emergencyPhoneDigits)
            put("guardianName", state.guardianName)
            put("guardianPhoneDigits", state.guardianPhoneDigits)
            put("guardianConsent", state.guardianConsent)
            put("healthNotes", state.healthNotes)
            put("weightKgInput", state.weightKgInput)
            put("hasPriorTraining", state.hasPriorTraining)
            put("priorStyle", state.priorStyle)
            put("priorBelt", state.priorBelt)
        }.toString()
        prefs.edit().putString(KEY_DRAFT_JSON, json).apply()
    }

    override fun load(): StudentSelfRegisterUiState? {
        val raw = prefs.getString(KEY_DRAFT_JSON, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            StudentSelfRegisterUiState(
                currentStep = obj.optInt("currentStep", 1).coerceIn(1, 4),
                photoUri = obj.optString("photoUri", ""),
                firstName = obj.optString("firstName", ""),
                fatherName = obj.optString("fatherName", ""),
                grandfatherName = obj.optString("grandfatherName", ""),
                dateOfBirth = obj.optString("dateOfBirth", ""),
                useEthiopianCalendar = obj.optBoolean("useEthiopianCalendar", false),
                gender = obj.optString("gender", ""),
                phoneDigits = obj.optString("phoneDigits", ""),
                address = obj.optString("address", ""),
                emergencyContact = obj.optString("emergencyContact", ""),
                emergencyRelationship = obj.optString("emergencyRelationship", ""),
                emergencyPhoneDigits = obj.optString("emergencyPhoneDigits", ""),
                guardianName = obj.optString("guardianName", ""),
                guardianPhoneDigits = obj.optString("guardianPhoneDigits", ""),
                guardianConsent = obj.optBoolean("guardianConsent", false),
                healthNotes = obj.optString("healthNotes", ""),
                weightKgInput = obj.optString("weightKgInput", ""),
                hasPriorTraining = obj.optBoolean("hasPriorTraining", false),
                priorStyle = obj.optString("priorStyle", ""),
                priorBelt = obj.optString("priorBelt", ""),
                hasLoadedDraft = true
            )
        }.getOrNull()
    }

    override fun clear() {
        prefs.edit().remove(KEY_DRAFT_JSON).apply()
    }

    private companion object {
        const val PREFS_NAME = "biruk_registration_draft"
        const val KEY_DRAFT_JSON = "draft_json"
    }
}

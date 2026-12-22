package com.example.core.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AdminSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "biruk_secure_auth")

data class NotificationPreferences(
    val masterEnabled: Boolean = true,
    val paymentReminders: Boolean = true,
    val examAlerts: Boolean = true,
    val scheduleUpdates: Boolean = true,
    val academyAnnouncements: Boolean = true
)

interface TokenStorage {
    suspend fun saveSession(session: AdminSession)
    suspend fun loadSession(): AdminSession?
    suspend fun clearSession()
    fun observeEthiopianCalendarEnabled(): Flow<Boolean>
    suspend fun setEthiopianCalendarEnabled(enabled: Boolean)
    fun observeLanguageCode(): Flow<String> = flowOf("en")
    suspend fun setLanguageCode(languageCode: String) {}
    fun observeOnboardingCompleted(): Flow<Boolean> = flowOf(true)
    suspend fun setOnboardingCompleted(completed: Boolean) {}
    fun observeThemeMode(): Flow<String> = flowOf("system")
    suspend fun setThemeMode(mode: String) {}
    fun observeNotificationPreferences(): Flow<NotificationPreferences> = flowOf(NotificationPreferences())
    suspend fun setNotificationPreferences(prefs: NotificationPreferences) {}
    fun observeBiometricUnlockEnabled(): Flow<Boolean> = flowOf(false)
    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {}
    suspend fun saveAcademyBankConfig(config: AcademyBankAccountRequest) {}
    suspend fun loadAcademyBankConfig(): AcademyBankAccountRequest? = null
}

class AndroidKeystoreTokenStorage(
    private val context: Context,
    private val secretKeyOverride: ((Boolean) -> SecretKey?)? = null
) : TokenStorage {

    private companion object {
        const val KEY_ALIAS = "biruk_taekwondo_auth_aes_key"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128

        val KEY_ENCRYPTED_SESSION = stringPreferencesKey("encrypted_admin_session")
        val KEY_SESSION_IV = stringPreferencesKey("encrypted_admin_session_iv")
        val KEY_ETHIOPIAN_CALENDAR = booleanPreferencesKey("use_ethiopian_calendar")
        val KEY_LANGUAGE_CODE = stringPreferencesKey("academy_language_code")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_THEME_MODE = stringPreferencesKey("academy_theme_mode")
        val KEY_NOTIF_MASTER = booleanPreferencesKey("notif_pref_master")
        val KEY_NOTIF_PAYMENTS = booleanPreferencesKey("notif_pref_payments")
        val KEY_NOTIF_EXAMS = booleanPreferencesKey("notif_pref_exams")
        val KEY_NOTIF_SCHEDULE = booleanPreferencesKey("notif_pref_schedule")
        val KEY_NOTIF_ANNOUNCEMENTS = booleanPreferencesKey("notif_pref_announcements")
        val KEY_BIOMETRIC_UNLOCK = booleanPreferencesKey("biometric_unlock_enabled")
        val KEY_BANK_NAME = stringPreferencesKey("academy_bank_name")
        val KEY_BANK_ACCOUNT_NUMBER = stringPreferencesKey("academy_bank_account_number")
        val KEY_BANK_ACCOUNT_HOLDER = stringPreferencesKey("academy_bank_account_holder")
    }

    override suspend fun saveSession(session: AdminSession) {
        if (!session.isAccountActiveAndVerified()) {
            clearSession()
            throw SecurityException("Refusing to persist unverified or inactive session.")
        }
        val payload = JSONObject().apply {
            put("token", session.token)
            put("email", session.email)
            put("displayName", session.displayName)
            put("role", session.role)
            put("userType", session.userType)
            put("studentId", session.studentId)
            put("accountStatus", session.accountStatus)
            put("isAccountActive", session.isAccountActive)
            if (session.expiresAtMillis != null) {
                put("expiresAtMillis", session.expiresAtMillis)
            }
        }.toString()

        val encryptedPair = encrypt(payload)
        if (encryptedPair == null) {
            clearSession()
            throw SecurityException("Secure AES-GCM key unavailable; session will remain memory-only.")
        }
        val (cipherBase64, ivBase64) = encryptedPair
        context.authDataStore.edit { prefs ->
            prefs[KEY_ENCRYPTED_SESSION] = cipherBase64
            prefs[KEY_SESSION_IV] = ivBase64
        }
    }

    override suspend fun loadSession(): AdminSession? {
        val prefs = context.authDataStore.data.first()
        val encrypted = prefs[KEY_ENCRYPTED_SESSION] ?: return null
        val iv = prefs[KEY_SESSION_IV] ?: return null

        val plainJson = decrypt(encrypted, iv)
        if (plainJson == null) {
            clearSession()
            return null
        }
        val parsed = runCatching {
            val obj = JSONObject(plainJson)
            val token = obj.optString("token", "")
            if (token.isBlank()) return@runCatching null
            AdminSession(
                token = token,
                email = obj.optString("email", ""),
                displayName = obj.optString("displayName", ""),
                role = obj.optString("role", ""),
                expiresAtMillis = if (obj.has("expiresAtMillis") && !obj.isNull("expiresAtMillis")) {
                    obj.optLong("expiresAtMillis")
                } else null,
                userType = obj.optString("userType", ""),
                studentId = obj.optString("studentId", ""),
                accountStatus = obj.optString("accountStatus", "active"),
                isAccountActive = obj.optBoolean("isAccountActive", true)
            )
        }.getOrNull()

        if (parsed == null || !parsed.isAccountActiveAndVerified()) {
            clearSession()
            return null
        }
        return parsed
    }

    override suspend fun clearSession() {
        context.authDataStore.edit { prefs ->
            prefs.remove(KEY_ENCRYPTED_SESSION)
            prefs.remove(KEY_SESSION_IV)
        }
    }

    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> {
        return context.authDataStore.data.map { prefs ->
            prefs[KEY_ETHIOPIAN_CALENDAR] ?: true
        }
    }

    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) {
        context.authDataStore.edit { prefs ->
            prefs[KEY_ETHIOPIAN_CALENDAR] = enabled
        }
    }

    override fun observeLanguageCode(): Flow<String> {
        return context.authDataStore.data.map { prefs ->
            prefs[KEY_LANGUAGE_CODE] ?: "en"
        }
    }

    override suspend fun setLanguageCode(languageCode: String) {
        val code = languageCode.trim().lowercase()
        val normalized = when {
            code.startsWith("am") -> "am"
            code.startsWith("om") || code.startsWith("or") -> "om"
            else -> "en"
        }
        context.authDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE_CODE] = normalized
        }
    }

    override fun observeOnboardingCompleted(): Flow<Boolean> {
        return context.authDataStore.data.map { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] ?: false
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.authDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    override fun observeThemeMode(): Flow<String> {
        return context.authDataStore.data.map { prefs ->
            prefs[KEY_THEME_MODE] ?: "system"
        }
    }

    override suspend fun setThemeMode(mode: String) {
        val normalized = when (mode.trim().lowercase()) {
            "light" -> "light"
            "dark" -> "dark"
            else -> "system"
        }
        context.authDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = normalized
        }
    }

    override fun observeNotificationPreferences(): Flow<NotificationPreferences> {
        return context.authDataStore.data.map { prefs ->
            NotificationPreferences(
                masterEnabled = prefs[KEY_NOTIF_MASTER] ?: true,
                paymentReminders = prefs[KEY_NOTIF_PAYMENTS] ?: true,
                examAlerts = prefs[KEY_NOTIF_EXAMS] ?: true,
                scheduleUpdates = prefs[KEY_NOTIF_SCHEDULE] ?: true,
                academyAnnouncements = prefs[KEY_NOTIF_ANNOUNCEMENTS] ?: true
            )
        }
    }

    override suspend fun setNotificationPreferences(prefs: NotificationPreferences) {
        context.authDataStore.edit { store ->
            store[KEY_NOTIF_MASTER] = prefs.masterEnabled
            store[KEY_NOTIF_PAYMENTS] = prefs.paymentReminders
            store[KEY_NOTIF_EXAMS] = prefs.examAlerts
            store[KEY_NOTIF_SCHEDULE] = prefs.scheduleUpdates
            store[KEY_NOTIF_ANNOUNCEMENTS] = prefs.academyAnnouncements
        }
    }

    override fun observeBiometricUnlockEnabled(): Flow<Boolean> {
        return context.authDataStore.data.map { prefs ->
            prefs[KEY_BIOMETRIC_UNLOCK] ?: false
        }
    }

    override suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.authDataStore.edit { store ->
            store[KEY_BIOMETRIC_UNLOCK] = enabled
        }
    }

    override suspend fun saveAcademyBankConfig(config: AcademyBankAccountRequest) {
        val bankName = config.bankName.trim()
        val bankAccountNumber = config.bankAccountNumber.trim()
        val bankAccountHolder = config.bankAccountHolder.trim()
        if (bankName.isBlank() && bankAccountNumber.isBlank()) return
        context.authDataStore.edit { prefs ->
            prefs[KEY_BANK_NAME] = bankName
            prefs[KEY_BANK_ACCOUNT_NUMBER] = bankAccountNumber
            prefs[KEY_BANK_ACCOUNT_HOLDER] = bankAccountHolder
        }
    }

    override suspend fun loadAcademyBankConfig(): AcademyBankAccountRequest? {
        val prefs = context.authDataStore.data.first()
        val bankName = prefs[KEY_BANK_NAME].orEmpty().trim()
        val bankAccountNumber = prefs[KEY_BANK_ACCOUNT_NUMBER].orEmpty().trim()
        val bankAccountHolder = prefs[KEY_BANK_ACCOUNT_HOLDER].orEmpty().trim()
        if (bankName.isBlank() && bankAccountNumber.isBlank()) return null
        return AcademyBankAccountRequest(
            bankName = bankName,
            bankAccountNumber = bankAccountNumber,
            bankAccountHolder = bankAccountHolder
        )
    }

    private fun getOrCreateKey(forceRecreate: Boolean = false): SecretKey? {
        secretKeyOverride?.let { provider ->
            return runCatching { provider(forceRecreate) }.getOrNull()
        }
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (forceRecreate && keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrNull()
    }

    private fun encrypt(plainText: String): Pair<String, String>? {
        val plainBytes = plainText.toByteArray(StandardCharsets.UTF_8)
        val secretKey = getOrCreateKey() ?: return null
        val firstAttempt = runCatching { encryptWithKey(plainBytes, secretKey) }.getOrNull()
        if (firstAttempt != null) return firstAttempt

        val regenerated = getOrCreateKey(forceRecreate = true) ?: return null
        return runCatching { encryptWithKey(plainBytes, regenerated) }.getOrNull()
    }

    private fun encryptWithKey(plainBytes: ByteArray, secretKey: SecretKey): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val encryptedBytes = cipher.doFinal(plainBytes)
        val cipherText = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        return cipherText to iv
    }

    private fun decrypt(cipherBase64: String, ivBase64: String): String? {
        if (ivBase64.isBlank() || ivBase64 == "jvm_fallback") {
            return null
        }
        val secretKey = getOrCreateKey() ?: return null
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val ivBytes = Base64.decode(ivBase64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(cipherBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, ivBytes))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrNull()
    }
}

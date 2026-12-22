package com.example.ui.screens.login

import android.content.Context
import androidx.compose.runtime.Immutable

/**
 * Honest abstraction for optional device biometric sign-in.
 *
 * NOTE: `androidx.biometric:biometric` is not currently included in `app/build.gradle.kts`,
 * and backend refresh-token unlock policy has not been configured.
 * This reports [BiometricAvailability.NOT_CONFIGURED] so no fake/dead-end fingerprint button
 * is ever shown until the dependency and keystore token unlock flow are enabled.
 */
enum class BiometricAvailability {
    AVAILABLE,
    NOT_CONFIGURED,
    UNAVAILABLE
}

@Immutable
data class BiometricPromptState(
    val availability: BiometricAvailability = BiometricAvailability.NOT_CONFIGURED,
    val label: String = "Use fingerprint"
)

interface BiometricAuthHelper {
    fun checkAvailability(context: Context): BiometricAvailability
    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )
}

object DefaultBiometricAuthHelper : BiometricAuthHelper {
    override fun checkAvailability(context: Context): BiometricAvailability =
        BiometricAvailability.NOT_CONFIGURED

    override fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        onError("Biometric sign-in is not configured in this build.")
    }
}

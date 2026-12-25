package com.centlore.data.biometric

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.centlore.domain.model.BiometricAvailability
import com.centlore.domain.model.BiometricCapabilities

// 封装 Android BiometricPrompt：分别检测指纹与面容硬件可用性，点击外部/取消绝不放行
class CentloreBiometricAuthenticator(
    private val appContext: Context,
) {
    fun checkCapabilities(): BiometricCapabilities {
        val pm = appContext.packageManager
        val manager = BiometricManager.from(appContext)
        val hasFingerprintHw = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val hasFaceHw = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            pm.hasSystemFeature(PackageManager.FEATURE_FACE)

        val strongRes = mapResult(manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG))
        val weakRes = mapResult(manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK))

        val fpAvailability = if (!hasFingerprintHw) {
            BiometricAvailability.NO_HARDWARE
        } else {
            if (strongRes == BiometricAvailability.AVAILABLE) strongRes else weakRes
        }
        val faceAvailability = if (!hasFaceHw) {
            BiometricAvailability.NO_HARDWARE
        } else {
            weakRes
        }
        return BiometricCapabilities(
            fingerprint = fpAvailability,
            face = faceAvailability,
        )
    }

    fun checkAvailability(): BiometricAvailability {
        val caps = checkCapabilities()
        return when {
            caps.anyAvailable -> BiometricAvailability.AVAILABLE
            caps.fingerprint == BiometricAvailability.NOT_ENROLLED ||
                caps.face == BiometricAvailability.NOT_ENROLLED -> BiometricAvailability.NOT_ENROLLED
            caps.fingerprint == BiometricAvailability.NO_HARDWARE &&
                caps.face == BiometricAvailability.NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "验证身份",
        subtitle: String = "",
        negativeButtonText: String = "取消",
        preferStrongOnly: Boolean = false,
        onSuccess: () -> Unit,
        onCanceled: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onCanceled()
                    } else {
                        onError(errString.toString())
                    }
                }
            },
        )

        val authenticators = if (preferStrongOnly) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        } else {
            ALLOWED_AUTHENTICATORS
        }

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(authenticators)
        if (subtitle.isNotBlank()) {
            builder.setSubtitle(subtitle)
        }

        prompt.authenticate(builder.build())
    }

    private fun mapResult(code: Int): BiometricAvailability = when (code) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.NO_HARDWARE
        else -> BiometricAvailability.UNAVAILABLE
    }

    companion object {
        private const val ALLOWED_AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
    }
}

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
        val faceAvailability = when {
            !hasFaceHw -> BiometricAvailability.NO_HARDWARE
            weakRes != BiometricAvailability.AVAILABLE -> weakRes
            else -> resolveAppFaceAvailability(hasFingerprintHw)
        }
        return BiometricCapabilities(
            fingerprint = fpAvailability,
            face = faceAvailability,
        )
    }

    // Android Class 1（2D 便捷人脸）仅允许锁屏使用，系统不对第三方应用开放 BiometricPrompt；
    // Android 12+ 通过平台 BiometricManager.getStrings(BIOMETRIC_WEAK) 准确甄别系统实际向应用开放的生物模态
    private fun resolveAppFaceAvailability(
        hasFingerprintHw: Boolean,
    ): BiometricAvailability {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val platformManager = appContext.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
            val strings = runCatching {
                platformManager?.getStrings(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK)
            }.getOrNull()
            val combined = listOfNotNull(
                strings?.buttonLabel?.toString(),
                strings?.settingName?.toString(),
                strings?.promptMessage?.toString(),
            ).joinToString(" ").lowercase()

            if (combined.isNotBlank()) {
                val mentionsFaceOrMulti = listOf("face", "面容", "人脸", "biometric", "生物").any { it in combined }
                val mentionsOnlyFingerprint = hasFingerprintHw &&
                    listOf("fingerprint", "指纹").any { it in combined } &&
                    !mentionsFaceOrMulti
                if (mentionsOnlyFingerprint) {
                    return BiometricAvailability.LOCKSCREEN_ONLY
                }
            }
        }
        return BiometricAvailability.AVAILABLE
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
    ): () -> Unit {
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
        return { runCatching { prompt.cancelAuthentication() } }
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

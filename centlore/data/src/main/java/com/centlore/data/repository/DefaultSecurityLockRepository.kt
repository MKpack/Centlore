package com.centlore.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.centlore.data.crypto.PinHashCrypto
import com.centlore.data.local.prefs.centloreSecurityDataStore
import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings
import com.centlore.domain.repository.SecurityLockRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

internal class DefaultSecurityLockRepository(
    private val context: Context,
) : SecurityLockRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val unlockedAtByDestination = ConcurrentHashMap<ProtectedDestination, Long>()
    private val _sessionUnlocked = MutableStateFlow<Set<ProtectedDestination>>(emptySet())
    @Volatile
    private var lastBackgroundedAtMs: Long = 0L

    private val lockSettingsState: StateFlow<SecurityLockSettings> =
        context.centloreSecurityDataStore.data
            .map { prefs ->
                val rawSet = prefs[KEY_PROTECTED_DESTINATIONS]
                val parsedDestinations = if (rawSet == null) {
                    setOf(ProtectedDestination.PROFILE_ACCOUNTS, ProtectedDestination.STATISTICS)
                } else {
                    rawSet.mapNotNull { ProtectedDestination.fromPersistedName(it) }.toSet()
                }
                val legacyBio = prefs[KEY_BIOMETRIC_ENABLED] ?: false
                val hasSplitFingerprint = prefs.contains(KEY_FINGERPRINT_ENABLED)
                val hasSplitFace = prefs.contains(KEY_FACE_ENABLED)
                val fingerprintEnabled = if (hasSplitFingerprint) {
                    prefs[KEY_FINGERPRINT_ENABLED] ?: false
                } else {
                    legacyBio
                }
                val faceEnabled = if (hasSplitFace) {
                    prefs[KEY_FACE_ENABLED] ?: false
                } else {
                    false
                }
                SecurityLockSettings(
                    isPinEnabled = prefs[KEY_PIN_ENABLED] ?: false,
                    isFingerprintEnabled = fingerprintEnabled,
                    isFaceEnabled = faceEnabled,
                    pinLength = prefs[KEY_PIN_LENGTH] ?: 6,
                    protectedDestinations = parsedDestinations,
                    autoLockTimeoutSeconds = prefs[KEY_AUTO_LOCK_TIMEOUT_SEC] ?: 60,
                    failedAttemptCount = prefs[KEY_FAILED_ATTEMPTS] ?: 0,
                    lockedUntilEpochMs = prefs[KEY_LOCKED_UNTIL_MS] ?: 0L,
                )
            }
            .stateIn(repoScope, SharingStarted.Eagerly, SecurityLockSettings())

    override fun currentLockSettings(): SecurityLockSettings = lockSettingsState.value

    override fun currentUnlockedDestinations(): Set<ProtectedDestination> = _sessionUnlocked.value

    override fun isUnlockRequiredSync(destination: ProtectedDestination): Boolean {
        val settings = lockSettingsState.value
        if (!settings.requiresUnlockFor(destination)) return false

        val unlockedAt = unlockedAtByDestination[destination] ?: return true
        val timeout = settings.autoLockTimeoutSeconds
        return when {
            timeout < 0 -> false // 本次使用内免重复验证
            timeout == 0 -> false // 仅本次停留期间有效，离开页面时由 clearUnlockedDestination 清除
            else -> {
                val elapsedSec = (System.currentTimeMillis() - unlockedAt) / 1000L
                if (elapsedSec <= timeout) {
                    false
                } else {
                    unlockedAtByDestination.remove(destination)
                    _sessionUnlocked.update { it - destination }
                    true
                }
            }
        }
    }

    override fun observeLockSettings(): Flow<SecurityLockSettings> = lockSettingsState

    override fun observeSessionUnlockedDestinations(): Flow<Set<ProtectedDestination>> =
        _sessionUnlocked.asStateFlow()

    override suspend fun isUnlockRequiredNow(destination: ProtectedDestination): Boolean {
        // 确保已读取最新偏好，再做同步过期校验
        observeLockSettings().first()
        return isUnlockRequiredSync(destination)
    }

    override suspend fun configurePin(rawPin: String) {
        val hashed = PinHashCrypto.hashPin(rawPin)
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_PIN_ENABLED] = true
            prefs[KEY_PIN_LENGTH] = rawPin.length
            prefs[KEY_PIN_SALT] = hashed.saltBase64
            prefs[KEY_PIN_HASH] = hashed.hashBase64
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKED_UNTIL_MS] = 0L
        }
    }

    override suspend fun changePin(oldPin: String, newPin: String): PinVerificationResult {
        val check = verifyPin(oldPin, targetDestination = null)
        if (check !is PinVerificationResult.Success) return check
        configurePin(newPin)
        return PinVerificationResult.Success
    }

    override suspend fun disablePin(currentPin: String): PinVerificationResult {
        val check = verifyPin(currentPin, targetDestination = null)
        if (check !is PinVerificationResult.Success) return check
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_PIN_ENABLED] = false
            prefs.remove(KEY_PIN_SALT)
            prefs.remove(KEY_PIN_HASH)
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKED_UNTIL_MS] = 0L
        }
        lockAllSessions()
        return PinVerificationResult.Success
    }

    override suspend fun verifyPin(
        rawPin: String,
        targetDestination: ProtectedDestination?,
    ): PinVerificationResult {
        val prefs = context.centloreSecurityDataStore.data.first()
        val enabled = prefs[KEY_PIN_ENABLED] ?: false
        val salt = prefs[KEY_PIN_SALT]
        val hash = prefs[KEY_PIN_HASH]
        if (!enabled || salt.isNullOrBlank() || hash.isNullOrBlank()) {
            return PinVerificationResult.PinNotConfigured
        }

        val now = System.currentTimeMillis()
        val lockedUntil = prefs[KEY_LOCKED_UNTIL_MS] ?: 0L
        if (lockedUntil > now) {
            val remainingSec = ((lockedUntil - now) / 1000L).coerceAtLeast(1L)
            return PinVerificationResult.LockedOut(remainingSec)
        }

        val matched = PinHashCrypto.verifyPin(rawPin, salt, hash)
        return if (matched) {
            context.centloreSecurityDataStore.edit { mutable ->
                mutable[KEY_FAILED_ATTEMPTS] = 0
                mutable[KEY_LOCKED_UNTIL_MS] = 0L
            }
            markUnlockedInternal(targetDestination)
            PinVerificationResult.Success
        } else {
            val nextFails = (prefs[KEY_FAILED_ATTEMPTS] ?: 0) + 1
            if (nextFails >= MAX_FAILED_ATTEMPTS) {
                val lockTarget = now + LOCKOUT_DURATION_MS
                context.centloreSecurityDataStore.edit { mutable ->
                    mutable[KEY_FAILED_ATTEMPTS] = 0
                    mutable[KEY_LOCKED_UNTIL_MS] = lockTarget
                }
                PinVerificationResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
            } else {
                context.centloreSecurityDataStore.edit { mutable ->
                    mutable[KEY_FAILED_ATTEMPTS] = nextFails
                }
                PinVerificationResult.InvalidPin(MAX_FAILED_ATTEMPTS - nextFails)
            }
        }
    }

    override suspend fun markUnlockedByBiometric(targetDestination: ProtectedDestination?) {
        context.centloreSecurityDataStore.edit { mutable ->
            mutable[KEY_FAILED_ATTEMPTS] = 0
            mutable[KEY_LOCKED_UNTIL_MS] = 0L
        }
        markUnlockedInternal(targetDestination)
    }

    override suspend fun setBiometricEnabled(enabled: Boolean) {
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_ENABLED] = enabled
            prefs[KEY_FINGERPRINT_ENABLED] = enabled
            if (!enabled) {
                prefs[KEY_FACE_ENABLED] = false
            }
        }
    }

    override suspend fun setFingerprintEnabled(enabled: Boolean) {
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_FINGERPRINT_ENABLED] = enabled
            val face = prefs[KEY_FACE_ENABLED] ?: false
            prefs[KEY_BIOMETRIC_ENABLED] = enabled || face
        }
        if (!enabled && !lockSettingsState.value.isPinEnabled && !lockSettingsState.value.isFaceEnabled) {
            lockAllSessions()
        }
    }

    override suspend fun setFaceEnabled(enabled: Boolean) {
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_FACE_ENABLED] = enabled
            val fp = prefs[KEY_FINGERPRINT_ENABLED] ?: false
            prefs[KEY_BIOMETRIC_ENABLED] = enabled || fp
        }
        if (!enabled && !lockSettingsState.value.isPinEnabled && !lockSettingsState.value.isFingerprintEnabled) {
            lockAllSessions()
        }
    }

    override suspend fun setProtectedDestinations(destinations: Set<ProtectedDestination>) {
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_PROTECTED_DESTINATIONS] = destinations.map { it.name }.toSet()
        }
    }

    override suspend fun setAutoLockTimeoutSeconds(seconds: Int) {
        val normalized = if (seconds < 0) -1 else seconds.coerceIn(0, 6000)
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_AUTO_LOCK_TIMEOUT_SEC] = normalized
        }
    }

    override fun clearUnlockedDestination(destination: ProtectedDestination) {
        unlockedAtByDestination.remove(destination)
        _sessionUnlocked.update { it - destination }
    }

    override fun onAppBackgrounded() {
        lastBackgroundedAtMs = System.currentTimeMillis()
    }

    override fun onAppForegrounded() {
        val bgAt = lastBackgroundedAtMs
        if (bgAt <= 0L) return
        lastBackgroundedAtMs = 0L
        val timeout = lockSettingsState.value.autoLockTimeoutSeconds
        if (timeout < 0) return
        val elapsedSec = (System.currentTimeMillis() - bgAt) / 1000L
        if (timeout == 0 || elapsedSec >= timeout) {
            lockAllSessions()
        }
    }

    override fun lockAllSessions() {
        unlockedAtByDestination.clear()
        _sessionUnlocked.value = emptySet()
    }

    private fun markUnlockedInternal(targetDestination: ProtectedDestination?) {
        val now = System.currentTimeMillis()
        if (targetDestination != null) {
            unlockedAtByDestination[targetDestination] = now
            _sessionUnlocked.update { it + targetDestination }
        }
    }

    companion object {
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L

        private val KEY_PIN_ENABLED = booleanPreferencesKey("sec_pin_enabled")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("sec_biometric_enabled")
        private val KEY_FINGERPRINT_ENABLED = booleanPreferencesKey("sec_fingerprint_enabled")
        private val KEY_FACE_ENABLED = booleanPreferencesKey("sec_face_enabled")
        private val KEY_PIN_LENGTH = intPreferencesKey("sec_pin_length")
        private val KEY_PIN_SALT = stringPreferencesKey("sec_pin_salt")
        private val KEY_PIN_HASH = stringPreferencesKey("sec_pin_hash")
        private val KEY_PROTECTED_DESTINATIONS = stringSetPreferencesKey("sec_protected_destinations")
        private val KEY_AUTO_LOCK_TIMEOUT_SEC = intPreferencesKey("sec_auto_lock_timeout_sec")
        private val KEY_FAILED_ATTEMPTS = intPreferencesKey("sec_failed_attempts")
        private val KEY_LOCKED_UNTIL_MS = longPreferencesKey("sec_locked_until_ms")
    }
}

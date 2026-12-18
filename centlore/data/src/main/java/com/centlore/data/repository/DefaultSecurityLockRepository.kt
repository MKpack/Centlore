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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

internal class DefaultSecurityLockRepository(
    private val context: Context,
) : SecurityLockRepository {

    private val unlockedAtByDestination = ConcurrentHashMap<ProtectedDestination, Long>()
    private val _sessionUnlocked = MutableStateFlow<Set<ProtectedDestination>>(emptySet())

    override fun observeLockSettings(): Flow<SecurityLockSettings> =
        context.centloreSecurityDataStore.data.map { prefs ->
            val rawSet = prefs[KEY_PROTECTED_DESTINATIONS]
            val parsedDestinations = if (rawSet == null) {
                setOf(ProtectedDestination.PROFILE_ACCOUNTS, ProtectedDestination.STATISTICS)
            } else {
                rawSet.mapNotNull { runCatching { ProtectedDestination.valueOf(it) }.getOrNull() }.toSet()
            }
            SecurityLockSettings(
                isPinEnabled = prefs[KEY_PIN_ENABLED] ?: false,
                isBiometricEnabled = prefs[KEY_BIOMETRIC_ENABLED] ?: false,
                pinLength = prefs[KEY_PIN_LENGTH] ?: 6,
                protectedDestinations = parsedDestinations,
                autoLockTimeoutSeconds = prefs[KEY_AUTO_LOCK_TIMEOUT_SEC] ?: 60,
                failedAttemptCount = prefs[KEY_FAILED_ATTEMPTS] ?: 0,
                lockedUntilEpochMs = prefs[KEY_LOCKED_UNTIL_MS] ?: 0L,
            )
        }

    override fun observeSessionUnlockedDestinations(): Flow<Set<ProtectedDestination>> =
        _sessionUnlocked.asStateFlow()

    override suspend fun isUnlockRequiredNow(destination: ProtectedDestination): Boolean {
        val settings = observeLockSettings().first()
        if (!settings.requiresUnlockFor(destination)) return false

        val unlockedAt = unlockedAtByDestination[destination] ?: return true
        val elapsedSec = (System.currentTimeMillis() - unlockedAt) / 1000L
        return if (elapsedSec <= settings.autoLockTimeoutSeconds) {
            false
        } else {
            unlockedAtByDestination.remove(destination)
            _sessionUnlocked.update { it - destination }
            true
        }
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
            prefs[KEY_BIOMETRIC_ENABLED] = false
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
        context.centloreSecurityDataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    override suspend fun setProtectedDestinations(destinations: Set<ProtectedDestination>) {
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_PROTECTED_DESTINATIONS] = destinations.map { it.name }.toSet()
        }
    }

    override suspend fun setAutoLockTimeoutSeconds(seconds: Int) {
        context.centloreSecurityDataStore.edit { prefs ->
            prefs[KEY_AUTO_LOCK_TIMEOUT_SEC] = seconds.coerceIn(0, 3600)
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
        private val KEY_PIN_LENGTH = intPreferencesKey("sec_pin_length")
        private val KEY_PIN_SALT = stringPreferencesKey("sec_pin_salt")
        private val KEY_PIN_HASH = stringPreferencesKey("sec_pin_hash")
        private val KEY_PROTECTED_DESTINATIONS = stringSetPreferencesKey("sec_protected_destinations")
        private val KEY_AUTO_LOCK_TIMEOUT_SEC = intPreferencesKey("sec_auto_lock_timeout_sec")
        private val KEY_FAILED_ATTEMPTS = intPreferencesKey("sec_failed_attempts")
        private val KEY_LOCKED_UNTIL_MS = longPreferencesKey("sec_locked_until_ms")
    }
}

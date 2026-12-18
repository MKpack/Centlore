package com.centlore.data.crypto

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.centlore.data.local.prefs.centloreSecurityDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.security.SecureRandom

// 为 SQLCipher 生成并托管 256-bit 随机数据库密钥，密文存入安全 DataStore，避免硬编码密码
internal class DatabasePassphraseProvider(
    private val context: Context,
    private val keystoreCrypto: KeystoreCryptoManager = KeystoreCryptoManager(),
) {
    fun getOrCreatePassphraseBlocking(): ByteArray = runBlocking {
        val prefs = context.centloreSecurityDataStore.data.first()
        val encryptedExisting = prefs[KEY_DB_PASSPHRASE_ENC]
        if (!encryptedExisting.isNullOrBlank()) {
            return@runBlocking keystoreCrypto.decryptFromBase64(encryptedExisting)
        }

        val freshKey = ByteArray(32)
        SecureRandom().nextBytes(freshKey)
        val encrypted = keystoreCrypto.encryptToBase64(freshKey)
        context.centloreSecurityDataStore.edit { mutable ->
            mutable[KEY_DB_PASSPHRASE_ENC] = encrypted
        }
        freshKey
    }

    companion object {
        private val KEY_DB_PASSPHRASE_ENC = stringPreferencesKey("db_passphrase_enc_v1")
    }
}

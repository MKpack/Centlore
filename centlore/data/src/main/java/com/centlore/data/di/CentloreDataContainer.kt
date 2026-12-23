package com.centlore.data.di

import android.content.Context
import com.centlore.data.backup.EncryptedBackupRepository
import com.centlore.data.biometric.CentloreBiometricAuthenticator
import com.centlore.data.crypto.DatabasePassphraseProvider
import com.centlore.data.local.db.CentloreDatabase
import com.centlore.data.local.storage.AttachmentStorageManager
import com.centlore.data.repository.DataStoreUserPreferencesRepository
import com.centlore.data.repository.DefaultSecurityLockRepository
import com.centlore.data.repository.RoomLedgerDataRepository
import com.centlore.domain.repository.BackupRepository
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.SecurityLockRepository
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ComputeAssetsSummaryUseCase
import com.centlore.domain.usecase.ConfigurePinLockUseCase
import com.centlore.domain.usecase.ManageCategoryUseCase
import com.centlore.domain.usecase.RecordTransactionUseCase
import com.centlore.domain.usecase.VerifyPageAccessUseCase

// 应用级数据与业务依赖容器（无重型框架开销，便于后续无缝迁移 Hilt）
class CentloreDataContainer(appContext: Context) {
    private val context = appContext.applicationContext

    private val passphraseProvider: DatabasePassphraseProvider by lazy {
        DatabasePassphraseProvider(context)
    }

    private val database: CentloreDatabase by lazy {
        CentloreDatabase.createEncrypted(context, passphraseProvider)
    }

    val ledgerRepository: LedgerDataRepository by lazy {
        RoomLedgerDataRepository(database)
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(context)
    }

    val securityLockRepository: SecurityLockRepository by lazy {
        DefaultSecurityLockRepository(context)
    }

    val biometricAuthenticator: CentloreBiometricAuthenticator by lazy {
        CentloreBiometricAuthenticator(context)
    }

    val attachmentStorageManager: AttachmentStorageManager by lazy {
        AttachmentStorageManager(context)
    }

    val backupRepository: BackupRepository by lazy {
        EncryptedBackupRepository(context, database, userPreferencesRepository)
    }

    val recordTransactionUseCase: RecordTransactionUseCase by lazy {
        RecordTransactionUseCase(ledgerRepository)
    }

    val manageCategoryUseCase: ManageCategoryUseCase by lazy {
        ManageCategoryUseCase(ledgerRepository)
    }

    val computeAssetsSummaryUseCase: ComputeAssetsSummaryUseCase by lazy {
        ComputeAssetsSummaryUseCase()
    }

    val configurePinLockUseCase: ConfigurePinLockUseCase by lazy {
        ConfigurePinLockUseCase(securityLockRepository)
    }

    val verifyPageAccessUseCase: VerifyPageAccessUseCase by lazy {
        VerifyPageAccessUseCase(securityLockRepository)
    }
}

package com.centlore.data.di

import android.content.Context
import com.centlore.data.biometric.CentloreBiometricAuthenticator
import com.centlore.data.local.storage.AttachmentStorageManager
import com.centlore.domain.repository.BackupRepository
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.SecurityLockRepository
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ComputeAssetsSummaryUseCase
import com.centlore.domain.usecase.ConfigurePinLockUseCase
import com.centlore.domain.usecase.ManageCategoryUseCase
import com.centlore.domain.usecase.RecordTransactionUseCase
import com.centlore.domain.usecase.VerifyPageAccessUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideCentloreDataContainer(
        @ApplicationContext context: Context,
    ): CentloreDataContainer = CentloreDataContainer(context)

    @Provides
    @Singleton
    fun provideLedgerDataRepository(
        container: CentloreDataContainer,
    ): LedgerDataRepository = container.ledgerRepository

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        container: CentloreDataContainer,
    ): UserPreferencesRepository = container.userPreferencesRepository

    @Provides
    @Singleton
    fun provideSecurityLockRepository(
        container: CentloreDataContainer,
    ): SecurityLockRepository = container.securityLockRepository

    @Provides
    @Singleton
    fun provideBiometricAuthenticator(
        container: CentloreDataContainer,
    ): CentloreBiometricAuthenticator = container.biometricAuthenticator

    @Provides
    @Singleton
    fun provideAttachmentStorageManager(
        container: CentloreDataContainer,
    ): AttachmentStorageManager = container.attachmentStorageManager

    @Provides
    @Singleton
    fun provideBackupRepository(
        container: CentloreDataContainer,
    ): BackupRepository = container.backupRepository

    @Provides
    @Singleton
    fun provideRecordTransactionUseCase(
        container: CentloreDataContainer,
    ): RecordTransactionUseCase = container.recordTransactionUseCase

    @Provides
    @Singleton
    fun provideManageCategoryUseCase(
        container: CentloreDataContainer,
    ): ManageCategoryUseCase = container.manageCategoryUseCase

    @Provides
    @Singleton
    fun provideComputeAssetsSummaryUseCase(
        container: CentloreDataContainer,
    ): ComputeAssetsSummaryUseCase = container.computeAssetsSummaryUseCase

    @Provides
    @Singleton
    fun provideConfigurePinLockUseCase(
        container: CentloreDataContainer,
    ): ConfigurePinLockUseCase = container.configurePinLockUseCase

    @Provides
    @Singleton
    fun provideVerifyPageAccessUseCase(
        container: CentloreDataContainer,
    ): VerifyPageAccessUseCase = container.verifyPageAccessUseCase
}

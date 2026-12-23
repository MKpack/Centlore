package com.centlore.data.di

import android.content.Context
import com.centlore.data.biometric.CentloreBiometricAuthenticator
import com.centlore.data.local.storage.AttachmentStorageManager
import com.centlore.domain.repository.BackupRepository
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.repository.SecurityLockRepository
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ComputeAssetsSummaryUseCase
import com.centlore.domain.usecase.ConfigurePinLockUseCase
import com.centlore.domain.usecase.ManageAccountUseCase
import com.centlore.domain.usecase.ManageCategoryAndProductUseCase
import com.centlore.domain.usecase.ManageCategoryUseCase
import com.centlore.domain.usecase.ManageEventUseCase
import com.centlore.domain.usecase.ManageQuickTemplateUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import com.centlore.domain.usecase.RecordTransactionUseCase
import com.centlore.domain.usecase.SubmitTransactionUseCase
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
    fun provideMediaRepository(
        container: CentloreDataContainer,
    ): MediaRepository = container.mediaRepository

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
    fun provideObserveLedgerDomainSnapshotUseCase(
        container: CentloreDataContainer,
    ): ObserveLedgerDomainSnapshotUseCase = container.observeLedgerDomainSnapshotUseCase

    @Provides
    @Singleton
    fun provideRecordTransactionUseCase(
        container: CentloreDataContainer,
    ): RecordTransactionUseCase = container.recordTransactionUseCase

    @Provides
    @Singleton
    fun provideSubmitTransactionUseCase(
        container: CentloreDataContainer,
    ): SubmitTransactionUseCase = container.submitTransactionUseCase

    @Provides
    @Singleton
    fun provideManageAccountUseCase(
        container: CentloreDataContainer,
    ): ManageAccountUseCase = container.manageAccountUseCase

    @Provides
    @Singleton
    fun provideManageEventUseCase(
        container: CentloreDataContainer,
    ): ManageEventUseCase = container.manageEventUseCase

    @Provides
    @Singleton
    fun provideManageCategoryUseCase(
        container: CentloreDataContainer,
    ): ManageCategoryUseCase = container.manageCategoryUseCase

    @Provides
    @Singleton
    fun provideManageCategoryAndProductUseCase(
        container: CentloreDataContainer,
    ): ManageCategoryAndProductUseCase = container.manageCategoryAndProductUseCase

    @Provides
    @Singleton
    fun provideManageQuickTemplateUseCase(
        container: CentloreDataContainer,
    ): ManageQuickTemplateUseCase = container.manageQuickTemplateUseCase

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

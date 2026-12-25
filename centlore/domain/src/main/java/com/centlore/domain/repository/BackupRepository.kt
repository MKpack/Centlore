package com.centlore.domain.repository

import com.centlore.domain.model.BackupLocalStats
import com.centlore.domain.model.BackupSummary
import java.io.InputStream
import java.io.OutputStream

interface BackupRepository {
    suspend fun getLocalStats(): BackupLocalStats
    suspend fun exportEncryptedBackup(
        outputStream: OutputStream,
        password: CharArray,
        includeMedia: Boolean = true,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): Result<BackupSummary>

    suspend fun inspectEncryptedBackup(
        inputStream: InputStream,
        password: CharArray,
    ): Result<BackupSummary>

    suspend fun restoreEncryptedBackup(
        inputStream: InputStream,
        password: CharArray,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): Result<BackupSummary>
}

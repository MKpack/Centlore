package com.centlore.app.feature.backup

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLocalMediaStore
import com.centlore.domain.model.BackupLocalStats
import com.centlore.domain.model.BackupSummary
import com.centlore.domain.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class BackupRestoreViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val backupRepository: BackupRepository,
    private val mediaStore: CentloreLocalMediaStore,
) : ViewModel() {

    private val _localStats = MutableStateFlow(BackupLocalStats())
    val localStats: StateFlow<BackupLocalStats> = _localStats.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        refreshLocalStats()
    }

    fun refreshLocalStats() {
        viewModelScope.launch {
            _localStats.value = runCatching { backupRepository.getLocalStats() }
                .getOrDefault(BackupLocalStats())
        }
    }

    suspend fun exportEncryptedBackup(
        targetUri: Uri,
        password: String,
        includeMedia: Boolean,
    ): Result<BackupSummary> {
        if (_isBusy.value) return Result.failure(IllegalStateException("正在处理中，请稍候"))
        _isBusy.value = true
        return try {
            withContext(Dispatchers.IO) {
                val out = appContext.contentResolver.openOutputStream(targetUri)
                    ?: return@withContext Result.failure(IllegalStateException("无法打开目标文件"))
                out.use { stream ->
                    backupRepository.exportEncryptedBackup(
                        outputStream = stream,
                        password = password.toCharArray(),
                        includeMedia = includeMedia,
                    )
                }
            }
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun inspectEncryptedBackup(
        sourceUri: Uri,
        password: String,
    ): Result<BackupSummary> {
        if (_isBusy.value) return Result.failure(IllegalStateException("正在处理中，请稍候"))
        _isBusy.value = true
        return try {
            withContext(Dispatchers.IO) {
                val input = appContext.contentResolver.openInputStream(sourceUri)
                    ?: return@withContext Result.failure(IllegalStateException("无法读取所选备份文件"))
                input.use { stream ->
                    backupRepository.inspectEncryptedBackup(
                        inputStream = stream,
                        password = password.toCharArray(),
                    )
                }
            }
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun restoreEncryptedBackup(
        sourceUri: Uri,
        password: String,
    ): Result<BackupSummary> {
        if (_isBusy.value) return Result.failure(IllegalStateException("正在处理中，请稍候"))
        _isBusy.value = true
        return try {
            val res = withContext(Dispatchers.IO) {
                val input = appContext.contentResolver.openInputStream(sourceUri)
                    ?: return@withContext Result.failure(IllegalStateException("无法读取所选备份文件"))
                input.use { stream ->
                    backupRepository.restoreEncryptedBackup(
                        inputStream = stream,
                        password = password.toCharArray(),
                    )
                }
            }
            if (res.isSuccess) {
                mediaStore.refreshStandaloneEventPhotos()
                refreshLocalStats()
            }
            res
        } finally {
            _isBusy.value = false
        }
    }
}

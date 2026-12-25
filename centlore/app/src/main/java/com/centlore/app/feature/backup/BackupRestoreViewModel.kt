package com.centlore.app.feature.backup

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.domain.model.BackupLocalStats
import com.centlore.domain.model.BackupSummary
import com.centlore.domain.repository.BackupRepository
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class ExportCompletedResult(
    val summary: BackupSummary,
    val fileName: String,
    val displayPath: String,
    val fileUri: Uri?,
    val folderUri: Uri?,
)

data class ExportDirectoryUi(
    val treeUri: String? = null,
    val displayPath: String = BackupRestoreViewModel.DEFAULT_EXPORT_PATH_LABEL,
    val isCustom: Boolean = false,
)

@HiltViewModel
class BackupRestoreViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val backupRepository: BackupRepository,
    private val mediaRepository: MediaRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _localStats = MutableStateFlow(BackupLocalStats())
    val localStats: StateFlow<BackupLocalStats> = _localStats.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _progressStage = MutableStateFlow("")
    val progressStage: StateFlow<String> = _progressStage.asStateFlow()

    val exportDirectory: StateFlow<ExportDirectoryUi> = userPreferencesRepository
        .observeUserProfile()
        .map { profile ->
            val customUri = profile.backupExportDirUri?.takeIf { it.isNotBlank() }
            if (customUri != null) {
                ExportDirectoryUi(
                    treeUri = customUri,
                    displayPath = profile.backupExportDirLabel.ifBlank { formatTreeUriLabel(customUri) },
                    isCustom = true,
                )
            } else {
                ExportDirectoryUi(
                    treeUri = null,
                    displayPath = DEFAULT_EXPORT_PATH_LABEL,
                    isCustom = false,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ExportDirectoryUi(),
        )

    init {
        refreshLocalStats()
    }

    fun refreshLocalStats() {
        viewModelScope.launch {
            _localStats.value = runCatching { backupRepository.getLocalStats() }
                .getOrDefault(BackupLocalStats())
        }
    }

    fun saveCustomExportDirectory(treeUri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appContext.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val label = formatTreeUriLabel(treeUri.toString())
        viewModelScope.launch {
            userPreferencesRepository.updateBackupExportDirectory(treeUri.toString(), label)
        }
    }

    fun resetDefaultExportDirectory() {
        viewModelScope.launch {
            userPreferencesRepository.updateBackupExportDirectory(null, "")
        }
    }

    fun queryPickedFileName(uri: Uri): String {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "backup.centlore"
    }

    suspend fun exportToConfiguredLocation(
        password: String,
        includeMedia: Boolean = true,
    ): Result<ExportCompletedResult> {
        if (_isBusy.value) return Result.failure(IllegalStateException("正在处理中，请稍候"))
        _isBusy.value = true
        _progress.value = 0.05f
        _progressStage.value = "正在准备导出…"
        return try {
            withContext(Dispatchers.IO) {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
                val fileName = "Centlore_Backup_$stamp.centlore"
                val profile = userPreferencesRepository.observeUserProfile().first()
                val customTreeStr = profile.backupExportDirUri?.takeIf { it.isNotBlank() }

                val onProgressCb: (Float, String) -> Unit = { frac, stage ->
                    _progress.value = frac.coerceIn(0f, 1f)
                    _progressStage.value = stage
                }

                // 优先尝试用户自定义 SAF 目录
                if (customTreeStr != null) {
                    val treeUri = Uri.parse(customTreeStr)
                    val customExport = runCatching {
                        val docId = DocumentsContract.getTreeDocumentId(treeUri)
                        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val createdUri = DocumentsContract.createDocument(
                            appContext.contentResolver,
                            parentDocUri,
                            "application/octet-stream",
                            fileName,
                        ) ?: error("无法在所选目录创建文件")
                        val out = appContext.contentResolver.openOutputStream(createdUri)
                            ?: error("无法写入目标文件")
                        val res = out.use { stream ->
                            backupRepository.exportEncryptedBackup(
                                outputStream = stream,
                                password = password.toCharArray(),
                                includeMedia = includeMedia,
                                onProgress = onProgressCb,
                            )
                        }
                        if (res.isFailure) {
                            runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, createdUri) }
                            throw res.exceptionOrNull() ?: IllegalStateException("导出失败")
                        }
                        val dirLabel = profile.backupExportDirLabel.ifBlank { formatTreeUriLabel(customTreeStr) }
                        ExportCompletedResult(
                            summary = res.getOrThrow(),
                            fileName = fileName,
                            displayPath = "$dirLabel/$fileName",
                            fileUri = createdUri,
                            folderUri = treeUri,
                        )
                    }
                    if (customExport.isSuccess) {
                        return@withContext customExport
                    }
                }

                // 默认导出到 Download/Centlore
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$DEFAULT_SUBDIR")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = appContext.contentResolver
                    val targetUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("无法在下载目录创建备份文件"))
                    val out = resolver.openOutputStream(targetUri)
                        ?: return@withContext Result.failure(IllegalStateException("无法写入备份文件"))
                    val res = out.use { stream ->
                        backupRepository.exportEncryptedBackup(
                            outputStream = stream,
                            password = password.toCharArray(),
                            includeMedia = includeMedia,
                            onProgress = onProgressCb,
                        )
                    }
                    if (res.isFailure) {
                        runCatching { resolver.delete(targetUri, null, null) }
                        return@withContext Result.failure(res.exceptionOrNull() ?: IllegalStateException("导出失败"))
                    }
                    val doneValues = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    runCatching { resolver.update(targetUri, doneValues, null, null) }
                    Result.success(
                        ExportCompletedResult(
                            summary = res.getOrThrow(),
                            fileName = fileName,
                            displayPath = "$DEFAULT_EXPORT_PATH_LABEL/$fileName",
                            fileUri = targetUri,
                            folderUri = null,
                        ),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    val publicDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        DEFAULT_SUBDIR,
                    )
                    val targetDir = if (publicDir.exists() || publicDir.mkdirs()) {
                        publicDir
                    } else {
                        File(appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), DEFAULT_SUBDIR).apply { mkdirs() }
                    }
                    val targetFile = File(targetDir, fileName)
                    val res = targetFile.outputStream().use { stream ->
                        backupRepository.exportEncryptedBackup(
                            outputStream = stream,
                            password = password.toCharArray(),
                            includeMedia = includeMedia,
                            onProgress = onProgressCb,
                        )
                    }
                    if (res.isFailure) {
                        runCatching { targetFile.delete() }
                        return@withContext Result.failure(res.exceptionOrNull() ?: IllegalStateException("导出失败"))
                    }
                    Result.success(
                        ExportCompletedResult(
                            summary = res.getOrThrow(),
                            fileName = fileName,
                            displayPath = targetFile.absolutePath,
                            fileUri = Uri.fromFile(targetFile),
                            folderUri = Uri.fromFile(targetDir),
                        ),
                    )
                }
            }
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun restoreFromUri(
        sourceUri: Uri,
        password: String,
    ): Result<BackupSummary> {
        if (_isBusy.value) return Result.failure(IllegalStateException("正在处理中，请稍候"))
        _isBusy.value = true
        _progress.value = 0.05f
        _progressStage.value = "正在读取备份文件…"
        return try {
            val res = withContext(Dispatchers.IO) {
                val input = appContext.contentResolver.openInputStream(sourceUri)
                    ?: return@withContext Result.failure(IllegalStateException("无法读取所选备份文件"))
                input.use { stream ->
                    backupRepository.restoreEncryptedBackup(
                        inputStream = stream,
                        password = password.toCharArray(),
                        onProgress = { frac, stage ->
                            _progress.value = frac.coerceIn(0f, 1f)
                            _progressStage.value = stage
                        },
                    )
                }
            }
            if (res.isSuccess) {
                mediaRepository.refreshStandaloneEventPhotos()
                refreshLocalStats()
            }
            res
        } finally {
            _isBusy.value = false
        }
    }

    fun openExportedLocation(context: Context, result: ExportCompletedResult): Boolean {
        val candidates = buildList {
            // 1) 若是自定义 SAF 目录，直接用系统文档视图打开目录
            result.folderUri?.takeIf { it.scheme == "content" }?.let { tree ->
                val docId = runCatching { DocumentsContract.getTreeDocumentId(tree) }.getOrNull()
                val docUri = if (docId != null) {
                    DocumentsContract.buildDocumentUriUsingTree(tree, docId)
                } else {
                    tree
                }
                add(
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
            // 2) 默认下载目录：跳转系统「下载」管理器 / 文件管理
            add(
                Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            // 3) 若存在 content URI，兜底打开系统文件选择器定位
            result.fileUri?.takeIf { it.scheme == "content" }?.let { uri ->
                add(
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        }
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return false
    }

    private fun formatTreeUriLabel(rawUri: String): String {
        val decoded = runCatching { Uri.decode(rawUri) }.getOrDefault(rawUri)
        val afterTree = decoded.substringAfter("/tree/", decoded)
        val clean = afterTree.substringAfter("primary:", afterTree)
        return clean.ifBlank { DEFAULT_EXPORT_PATH_LABEL }
    }

    companion object {
        const val DEFAULT_SUBDIR = "Centlore"
        const val DEFAULT_EXPORT_PATH_LABEL = "Download/Centlore"
    }
}

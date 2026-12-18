package com.centlore.data.local.storage

import android.content.Context
import java.io.File
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

// 账单关联图片私有目录管理器：统一按 attachments/yyyy-MM/<uuid>.jpg 平铺分桶，与业务事件完全解耦
class AttachmentStorageManager(appContext: Context) {
    private val rootDir: File = appContext.applicationContext.filesDir

    fun createRelativePath(extension: String = "jpg"): String {
        val monthBucket = YearMonth.now().format(MONTH_FORMATTER)
        val safeExt = extension.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "jpg" }
        return "$BASE_DIR/$monthBucket/${UUID.randomUUID()}.$safeExt"
    }

    fun resolveFile(relativePath: String): File {
        val target = File(rootDir, relativePath)
        target.parentFile?.mkdirs()
        return target
    }

    fun deleteFileIfExists(relativePath: String): Boolean {
        val target = File(rootDir, relativePath)
        return target.exists() && target.delete()
    }

    companion object {
        const val BASE_DIR = "attachments"
        private val MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM")
    }
}

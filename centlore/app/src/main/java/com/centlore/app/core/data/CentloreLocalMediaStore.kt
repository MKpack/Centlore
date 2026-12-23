package com.centlore.app.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.repository.LedgerDataRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

// 独立本地媒体文件管理器（Hilt @Singleton）：负责账单附图、事件无消费独立相册照与自定义贴纸小图持久化
@Singleton
class CentloreLocalMediaStore @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val ledgerDataRepository: LedgerDataRepository,
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _standaloneEventPhotos = MutableStateFlow<Map<String, List<StandaloneEventPhoto>>>(emptyMap())
    val standaloneEventPhotos: StateFlow<Map<String, List<StandaloneEventPhoto>>> = _standaloneEventPhotos.asStateFlow()

    init {
        refreshStandaloneEventPhotos()
    }

    fun refreshStandaloneEventPhotos() {
        ioScope.launch {
            _standaloneEventPhotos.value = scanStandaloneEventPhotos()
        }
    }

    fun addStandaloneEventPhotos(eventId: String, uris: List<Uri>) {
        if (eventId.isBlank() || uris.isEmpty()) return
        ioScope.launch {
            val eventDir = File(File(appContext.filesDir, "event_photos"), eventId).apply { mkdirs() }
            val nowBase = System.currentTimeMillis()
            uris.forEachIndexed { idx, uri ->
                val mime = runCatching { appContext.contentResolver.getType(uri) }.getOrNull().orEmpty()
                val ext = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(mime)
                    ?.lowercase()
                    ?.filter { it.isLetterOrDigit() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: if (mime.startsWith("video/")) "mp4" else "jpg"
                val stamp = nowBase + idx
                val dest = File(eventDir, "${stamp}_${UUID.randomUUID()}.$ext")
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
            _standaloneEventPhotos.value = scanStandaloneEventPhotos()
        }
    }

    fun deleteStandaloneEventPhoto(eventId: String, photoId: String) {
        if (eventId.isBlank() || photoId.isBlank()) return
        val target = _standaloneEventPhotos.value[eventId]?.firstOrNull { it.id == photoId }
        _standaloneEventPhotos.update { current ->
            val filtered = current[eventId].orEmpty().filterNot { it.id == photoId }
            if (filtered.isEmpty()) current - eventId else current + (eventId to filtered)
        }
        ioScope.launch {
            runCatching { target?.file?.delete() }
            _standaloneEventPhotos.value = scanStandaloneEventPhotos()
        }
    }

    fun deleteTransactionAttachment(attachmentId: String, relativePath: String?) {
        if (attachmentId.isBlank()) return
        ioScope.launch {
            ledgerDataRepository.deleteTransactionAttachment(attachmentId)
            if (!relativePath.isNullOrBlank()) {
                runCatching {
                    val f = File(appContext.filesDir, relativePath)
                    if (f.exists()) f.delete()
                }
            }
        }
    }

    suspend fun persistMediaAttachments(
        mediaItems: List<Pair<Uri, Boolean>>,
    ): List<TransactionAttachmentRecord> = withContext(Dispatchers.IO) {
        if (mediaItems.isEmpty()) return@withContext emptyList()
        val now = LocalDate.now()
        val ymFolder = "%04d-%02d".format(now.year, now.monthValue)
        val dir = File(File(appContext.filesDir, "attachments"), ymFolder).apply { mkdirs() }
        val result = mutableListOf<TransactionAttachmentRecord>()
        mediaItems.forEachIndexed { idx, (uri, isVideo) ->
            val mime = runCatching { appContext.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mime)
                ?.lowercase()
                ?.filter { it.isLetterOrDigit() }
                ?.takeIf { it.isNotEmpty() }
                ?: if (isVideo) "mp4" else "jpg"
            val fileName = "${UUID.randomUUID()}.$ext"
            val dest = File(dir, fileName)
            val copied = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                dest.exists() && dest.length() > 0L
            }.getOrDefault(false)
            if (copied) {
                result += TransactionAttachmentRecord(
                    id = "att_${UUID.randomUUID()}",
                    transactionId = "",
                    relativePath = "attachments/$ymFolder/$fileName",
                    caption = if (isVideo) "VIDEO" else "IMAGE",
                    sortOrder = idx,
                )
            }
        }
        result
    }

    suspend fun persistStickerImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return@withContext null
            val side = minOf(raw.width, raw.height).coerceAtLeast(1)
            val x = (raw.width - side) / 2
            val y = (raw.height - side) / 2
            val cropped = Bitmap.createBitmap(raw, x, y, side, side)
            val scaled = if (side > 256) Bitmap.createScaledBitmap(cropped, 256, 256, true) else cropped
            val dir = File(appContext.filesDir, "stickers").apply { mkdirs() }
            val fileName = "sticker_${UUID.randomUUID()}.jpg"
            val dest = File(dir, fileName)
            dest.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== raw) cropped.recycle()
            raw.recycle()
            "stickers/$fileName"
        }.getOrNull()
    }

    private fun scanStandaloneEventPhotos(): Map<String, List<StandaloneEventPhoto>> {
        val root = File(appContext.filesDir, "event_photos")
        if (!root.exists() || !root.isDirectory) return emptyMap()
        val result = LinkedHashMap<String, List<StandaloneEventPhoto>>()
        root.listFiles()?.filter { it.isDirectory }?.forEach { eventDir ->
            val evId = eventDir.name
            val photos = eventDir.listFiles()
                ?.filter { it.isFile && it.length() > 0L }
                ?.map { f ->
                    val prefix = f.name.substringBefore('_').toLongOrNull()
                    val ts = prefix ?: f.lastModified()
                    val ext = f.extension.lowercase()
                    val video = ext in setOf("mp4", "mkv", "mov", "webm", "3gp", "m4v")
                    StandaloneEventPhoto(
                        id = "evphoto_${evId}_${f.name}",
                        eventId = evId,
                        file = f,
                        isVideo = video,
                        createdAtEpochMs = ts,
                    )
                }
                ?.sortedByDescending { it.createdAtEpochMs }
                .orEmpty()
            if (photos.isNotEmpty()) {
                result[evId] = photos
            }
        }
        return result
    }
}

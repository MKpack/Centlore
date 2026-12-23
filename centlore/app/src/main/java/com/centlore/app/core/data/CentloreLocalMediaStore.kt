package com.centlore.app.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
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
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class MediaPersistRequest(
    val uri: Uri,
    val isVideo: Boolean,
    val capturedAtEpochMs: Long? = null,
)

// 为应用内直接拍照创建私有 FileProvider 输出 URI（不写入系统相册 DCIM）
fun createPrivateCameraOutputUri(context: Context): Pair<Uri, File> {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "cap_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return uri to file
}

// 从相册图片/视频精准提取原始拍摄时间戳（优先级：EXIF DateTimeOriginal -> Video Metadata -> MediaStore DATE_TAKEN/DATE_MODIFIED -> 当前时间）
fun extractMediaCaptureEpochMs(
    context: Context,
    uri: Uri,
    isVideo: Boolean = false,
): Long {
    val minValidEpochMs = 946_684_800_000L // 2000-01-01T00:00:00Z
    val maxValidEpochMs = System.currentTimeMillis() + 86_400_000L * 2L

    fun Long?.takeValid(): Long? = this?.takeIf { it in minValidEpochMs..maxValidEpochMs }

    // 1) 图片优先读取 EXIF 原始拍摄时间
    if (!isVideo) {
        val exifMs = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val rawDate = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                val offsetStr = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
                        ?: exif.getAttribute(ExifInterface.TAG_OFFSET_TIME)
                } else {
                    null
                }
                parseExifDateTimeToEpochMs(rawDate, offsetStr)
            }
        }.getOrNull().takeValid()
        if (exifMs != null) return exifMs
    } else {
        // 2) 视频读取封装元数据拍摄时间
        val videoMs = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                parseVideoMetadataDateToEpochMs(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE))
            } finally {
                retriever.release()
            }
        }.getOrNull().takeValid()
        if (videoMs != null) return videoMs
    }

    // 3) 回退查询 MediaStore DATE_TAKEN / DATE_MODIFIED / DATE_ADDED
    val resolverMs = runCatching {
        val projection = arrayOf(
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.DATE_ADDED,
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val takenIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            if (takenIdx >= 0 && !cursor.isNull(takenIdx)) {
                cursor.getLong(takenIdx).takeValid()?.let { return@use it }
            }
            val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            if (modIdx >= 0 && !cursor.isNull(modIdx)) {
                (cursor.getLong(modIdx) * 1000L).takeValid()?.let { return@use it }
            }
            val addIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
            if (addIdx >= 0 && !cursor.isNull(addIdx)) {
                (cursor.getLong(addIdx) * 1000L).takeValid()?.let { return@use it }
            }
            null
        }
    }.getOrNull().takeValid()
    if (resolverMs != null) return resolverMs

    // 4) 若为本地私有文件 URI，尝试取文件最后修改时间
    if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
        File(uri.path!!).lastModified().takeValid()?.let { return it }
    }

    return System.currentTimeMillis()
}

private fun parseExifDateTimeToEpochMs(raw: String?, offsetStr: String?): Long? {
    val clean = raw?.trim()?.takeIf { it.length >= 19 } ?: return null
    val normalized = clean.take(19)
    val dt = runCatching {
        LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US))
    }.getOrNull() ?: return null
    val zone = offsetStr?.trim()?.takeIf { it.isNotBlank() }?.let {
        runCatching { ZoneOffset.of(it) }.getOrNull()
    } ?: ZoneId.systemDefault()
    return dt.atZone(zone).toInstant().toEpochMilli()
}

private fun parseVideoMetadataDateToEpochMs(raw: String?): Long? {
    val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val patterns = listOf(
        "yyyyMMdd'T'HHmmss.SSS'Z'",
        "yyyyMMdd'T'HHmmss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd HH:mm:ss",
    )
    for (p in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(p, Locale.US).apply {
                if (p.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
            }.parse(clean)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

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

    suspend fun extractCaptureEpochMs(uri: Uri, isVideo: Boolean): Long = withContext(Dispatchers.IO) {
        extractMediaCaptureEpochMs(appContext, uri, isVideo)
    }

    fun addStandaloneEventPhotos(eventId: String, uris: List<Uri>) {
        if (eventId.isBlank() || uris.isEmpty()) return
        addStandaloneEventMediaRequests(
            eventId = eventId,
            requests = uris.map { uri ->
                val mime = runCatching { appContext.contentResolver.getType(uri) }.getOrNull().orEmpty()
                MediaPersistRequest(uri = uri, isVideo = mime.startsWith("video/"))
            },
        )
    }

    fun addStandaloneEventMediaRequests(eventId: String, requests: List<MediaPersistRequest>) {
        if (eventId.isBlank() || requests.isEmpty()) return
        ioScope.launch {
            val eventDir = File(File(appContext.filesDir, "event_photos"), eventId).apply { mkdirs() }
            requests.forEachIndexed { idx, req ->
                val mime = runCatching { appContext.contentResolver.getType(req.uri) }.getOrNull().orEmpty()
                val ext = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(mime)
                    ?.lowercase()
                    ?.filter { it.isLetterOrDigit() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: if (req.isVideo || mime.startsWith("video/")) "mp4" else "jpg"
                val capturedMs = req.capturedAtEpochMs
                    ?: extractMediaCaptureEpochMs(appContext, req.uri, req.isVideo)
                val dest = File(eventDir, "${capturedMs + idx}_${UUID.randomUUID()}.$ext")
                runCatching {
                    appContext.contentResolver.openInputStream(req.uri)?.use { input ->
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
        mediaItems: List<MediaPersistRequest>,
    ): List<TransactionAttachmentRecord> = withContext(Dispatchers.IO) {
        if (mediaItems.isEmpty()) return@withContext emptyList()
        val result = mutableListOf<TransactionAttachmentRecord>()
        mediaItems.forEachIndexed { idx, req ->
            val capturedMs = req.capturedAtEpochMs
                ?: extractMediaCaptureEpochMs(appContext, req.uri, req.isVideo)
            val dateForFolder = runCatching {
                Instant.ofEpochMilli(capturedMs).atZone(ZoneId.systemDefault()).toLocalDate()
            }.getOrElse { LocalDate.now() }
            val ymFolder = "%04d-%02d".format(dateForFolder.year, dateForFolder.monthValue)
            val dir = File(File(appContext.filesDir, "attachments"), ymFolder).apply { mkdirs() }

            val mime = runCatching { appContext.contentResolver.getType(req.uri) }.getOrNull().orEmpty()
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mime)
                ?.lowercase()
                ?.filter { it.isLetterOrDigit() }
                ?.takeIf { it.isNotEmpty() }
                ?: if (req.isVideo) "mp4" else "jpg"
            val fileName = "${UUID.randomUUID()}.$ext"
            val dest = File(dir, fileName)
            val copied = runCatching {
                appContext.contentResolver.openInputStream(req.uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                dest.exists() && dest.length() > 0L
            }.getOrDefault(false)
            if (copied) {
                result += TransactionAttachmentRecord(
                    id = "att_${UUID.randomUUID()}",
                    transactionId = "",
                    relativePath = "attachments/$ymFolder/$fileName",
                    caption = if (req.isVideo) "VIDEO" else "IMAGE",
                    sortOrder = idx,
                    createdAtEpochMs = capturedMs,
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

package com.centlore.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.centlore.domain.model.MediaPersistInput
import com.centlore.domain.model.PrivateCameraTarget
import com.centlore.domain.model.StandaloneEventPhotoRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

// :data 层本地媒体与相册仓储实现（封装 EXIF/MediaStore 拍摄时间提取、私有目录拍照、账单附图与事件相册持久化）
internal class LocalMediaRepositoryImpl(
    private val appContext: Context,
    private val ledgerDataRepository: LedgerDataRepository,
) : MediaRepository {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _standaloneEventPhotos =
        MutableStateFlow<Map<String, List<StandaloneEventPhotoRecord>>>(emptyMap())

    init {
        refreshStandaloneEventPhotos()
    }

    override fun observeStandaloneEventPhotos(): Flow<Map<String, List<StandaloneEventPhotoRecord>>> =
        _standaloneEventPhotos.asStateFlow()

    override fun refreshStandaloneEventPhotos() {
        ioScope.launch {
            _standaloneEventPhotos.value = scanStandaloneEventPhotos()
        }
    }

    override fun createPrivateCameraCaptureTarget(): PrivateCameraTarget? = runCatching {
        val dir = File(appContext.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "cap_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        PrivateCameraTarget(
            contentUriString = uri.toString(),
            absolutePath = file.absolutePath,
        )
    }.getOrNull()

    override suspend fun extractCaptureEpochMs(
        sourceUriString: String,
        isVideo: Boolean,
    ): Long = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(sourceUriString) }.getOrNull()
            ?: return@withContext System.currentTimeMillis()
        extractMediaCaptureEpochMsInternal(uri, isVideo)
    }

    override suspend fun addStandaloneEventPhotos(
        eventId: String,
        inputs: List<MediaPersistInput>,
    ) = withContext(Dispatchers.IO) {
        if (eventId.isBlank() || inputs.isEmpty()) return@withContext
        val eventDir = File(File(appContext.filesDir, "event_photos"), eventId).apply { mkdirs() }
        inputs.forEachIndexed { idx, req ->
            val uri = runCatching { Uri.parse(req.sourceUriString) }.getOrNull() ?: return@forEachIndexed
            val mime = runCatching { appContext.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mime)
                ?.lowercase()
                ?.filter { it.isLetterOrDigit() }
                ?.takeIf { it.isNotEmpty() }
                ?: if (req.isVideo || mime.startsWith("video/")) "mp4" else "jpg"
            val capturedMs = req.capturedAtEpochMs ?: extractMediaCaptureEpochMsInternal(uri, req.isVideo)
            val dest = File(eventDir, "${capturedMs + idx}_${UUID.randomUUID()}.$ext")
            runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
        _standaloneEventPhotos.value = scanStandaloneEventPhotos()
    }

    override suspend fun deleteStandaloneEventPhoto(eventId: String, photoId: String) = withContext(Dispatchers.IO) {
        if (eventId.isBlank() || photoId.isBlank()) return@withContext
        val target = _standaloneEventPhotos.value[eventId]?.firstOrNull { it.id == photoId }
        _standaloneEventPhotos.update { current ->
            val filtered = current[eventId].orEmpty().filterNot { it.id == photoId }
            if (filtered.isEmpty()) current - eventId else current + (eventId to filtered)
        }
        runCatching { target?.let { File(it.absolutePath).delete() } }
        _standaloneEventPhotos.value = scanStandaloneEventPhotos()
    }

    override suspend fun deleteTransactionAttachment(attachmentId: String, relativePath: String?) =
        withContext(Dispatchers.IO) {
            if (attachmentId.isBlank()) return@withContext
            ledgerDataRepository.deleteTransactionAttachment(attachmentId)
            if (!relativePath.isNullOrBlank()) {
                runCatching {
                    val f = File(appContext.filesDir, relativePath)
                    if (f.exists()) f.delete()
                }
            }
        }

    override suspend fun persistMediaAttachments(
        inputs: List<MediaPersistInput>,
    ): List<TransactionAttachmentRecord> = withContext(Dispatchers.IO) {
        if (inputs.isEmpty()) return@withContext emptyList()
        val result = mutableListOf<TransactionAttachmentRecord>()
        inputs.forEachIndexed { idx, req ->
            val uri = runCatching { Uri.parse(req.sourceUriString) }.getOrNull() ?: return@forEachIndexed
            val capturedMs = req.capturedAtEpochMs ?: extractMediaCaptureEpochMsInternal(uri, req.isVideo)
            val dateForFolder = runCatching {
                Instant.ofEpochMilli(capturedMs).atZone(ZoneId.systemDefault()).toLocalDate()
            }.getOrElse { LocalDate.now() }
            val ymFolder = "%04d-%02d".format(dateForFolder.year, dateForFolder.monthValue)
            val dir = File(File(appContext.filesDir, "attachments"), ymFolder).apply { mkdirs() }

            val mime = runCatching { appContext.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mime)
                ?.lowercase()
                ?.filter { it.isLetterOrDigit() }
                ?.takeIf { it.isNotEmpty() }
                ?: if (req.isVideo) "mp4" else "jpg"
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
                    caption = if (req.isVideo) "VIDEO" else "IMAGE",
                    sortOrder = idx,
                    createdAtEpochMs = capturedMs,
                )
            }
        }
        result
    }

    override suspend fun persistStickerImage(sourceUriString: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(sourceUriString)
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

    private fun extractMediaCaptureEpochMsInternal(uri: Uri, isVideo: Boolean): Long {
        val minValidEpochMs = 946_684_800_000L
        val maxValidEpochMs = System.currentTimeMillis() + 86_400_000L * 2L
        fun Long?.takeValid(): Long? = this?.takeIf { it in minValidEpochMs..maxValidEpochMs }

        if (!isVideo) {
            val exifMs = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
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
            val videoMs = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, uri)
                    parseVideoMetadataDateToEpochMs(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE))
                } finally {
                    retriever.release()
                }
            }.getOrNull().takeValid()
            if (videoMs != null) return videoMs
        }

        val resolverMs = runCatching {
            val projection = arrayOf(
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.DATE_ADDED,
            )
            appContext.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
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

        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            File(uri.path!!).lastModified().takeValid()?.let { return it }
        }
        return System.currentTimeMillis()
    }

    private fun parseExifDateTimeToEpochMs(raw: String?, offsetStr: String?): Long? {
        val clean = raw?.trim()?.takeIf { it.length >= 19 } ?: return null
        val dt = runCatching {
            LocalDateTime.parse(clean.take(19), DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US))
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

    private fun scanStandaloneEventPhotos(): Map<String, List<StandaloneEventPhotoRecord>> {
        val root = File(appContext.filesDir, "event_photos")
        if (!root.exists() || !root.isDirectory) return emptyMap()
        val result = LinkedHashMap<String, List<StandaloneEventPhotoRecord>>()
        root.listFiles()?.filter { it.isDirectory }?.forEach { eventDir ->
            val evId = eventDir.name
            val photos = eventDir.listFiles()
                ?.filter { it.isFile && it.length() > 0L }
                ?.map { f ->
                    val prefix = f.name.substringBefore('_').toLongOrNull()
                    val ts = prefix ?: f.lastModified()
                    val ext = f.extension.lowercase()
                    val video = ext in setOf("mp4", "mkv", "mov", "webm", "3gp", "m4v")
                    StandaloneEventPhotoRecord(
                        id = "evphoto_${evId}_${f.name}",
                        eventId = evId,
                        absolutePath = f.absolutePath,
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

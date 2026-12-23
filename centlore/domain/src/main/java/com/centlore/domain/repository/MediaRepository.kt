package com.centlore.domain.repository

import com.centlore.domain.model.MediaPersistInput
import com.centlore.domain.model.PrivateCameraTarget
import com.centlore.domain.model.StandaloneEventPhotoRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import kotlinx.coroutines.flow.Flow

// 媒体与私有相册仓储接口（纯 Kotlin，零 Android 依赖；具体 EXIF / FileProvider / 本地目录实现由 :data 承担）
interface MediaRepository {
    fun observeStandaloneEventPhotos(): Flow<Map<String, List<StandaloneEventPhotoRecord>>>
    fun refreshStandaloneEventPhotos()

    fun createPrivateCameraCaptureTarget(): PrivateCameraTarget?

    suspend fun extractCaptureEpochMs(
        sourceUriString: String,
        isVideo: Boolean,
    ): Long

    suspend fun addStandaloneEventPhotos(
        eventId: String,
        inputs: List<MediaPersistInput>,
    )

    suspend fun deleteStandaloneEventPhoto(
        eventId: String,
        photoId: String,
    )

    suspend fun deleteTransactionAttachment(
        attachmentId: String,
        relativePath: String?,
    )

    suspend fun persistMediaAttachments(
        inputs: List<MediaPersistInput>,
    ): List<TransactionAttachmentRecord>

    suspend fun persistStickerImage(
        sourceUriString: String,
    ): String?
}

package com.centlore.domain.model

data class StandaloneEventPhotoRecord(
    val id: String,
    val eventId: String,
    val absolutePath: String,
    val isVideo: Boolean,
    val createdAtEpochMs: Long,
)

data class MediaPersistInput(
    val sourceUriString: String,
    val isVideo: Boolean,
    val capturedAtEpochMs: Long? = null,
)

data class PrivateCameraTarget(
    val contentUriString: String,
    val absolutePath: String,
)

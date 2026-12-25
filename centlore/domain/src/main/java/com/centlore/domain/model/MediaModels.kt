package com.centlore.domain.model

// 直接添加到生活事件相册的独立照片/视频（无消费账单关联）
data class StandaloneEventPhotoRecord(
    val id: String,                 // 媒体唯一 ID
    val eventId: String,            // 所属生活事件 ID
    val absolutePath: String,       // App 私有目录绝对路径
    val isVideo: Boolean,           // 是否为视频文件
    val createdAtEpochMs: Long,     // 拍摄或添加时间戳（毫秒）
)

// 待持久化入库的待保存媒体输入项
data class MediaPersistInput(
    val sourceUriString: String,    // 原始来源 Uri（相册或私密拍照临时 Uri）
    val isVideo: Boolean,           // 是否为视频文件
    val capturedAtEpochMs: Long? = null, // EXIF / MediaStore 提取的拍摄时间戳（毫秒）
)

// 私密拍照输出目标（保存到 App 私有目录，不写入系统相册 DCIM）
data class PrivateCameraTarget(
    val contentUriString: String,   // FileProvider 授权给相机的 Content Uri
    val absolutePath: String,       // 对应本地私有文件绝对路径
)

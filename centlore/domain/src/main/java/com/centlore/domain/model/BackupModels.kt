package com.centlore.domain.model

// 加密备份文件（.centlore）清单摘要
data class BackupSummary(
    val schemaVersion: Int,             // 数据库结构版本号
    val exportedAtEpochMs: Long,        // 备份导出时间戳（毫秒）
    val accountCount: Int,              // 包含账户数量
    val eventCount: Int,                // 包含生活事件数量
    val categoryCount: Int,             // 包含分类数量
    val merchantProductCount: Int,      // 包含门店商品数量
    val transactionCount: Int,          // 包含账单笔数
    val mediaFileCount: Int,            // 包含本地照片/视频文件数
    val includeMedia: Boolean,          // 本次备份是否打包媒体文件
    val archiveSizeBytes: Long = 0L,    // 生成的加密包体积（字节）
)

// 当前设备本地可备份数据体量统计
data class BackupLocalStats(
    val accountCount: Int = 0,          // 本地账户数
    val eventCount: Int = 0,            // 本地生活事件数
    val transactionCount: Int = 0,      // 本地账单数
    val mediaFileCount: Int = 0,        // 本地媒体文件数
    val estimatedMediaBytes: Long = 0L, // 本地媒体文件预估总大小（字节）
)

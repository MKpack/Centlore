package com.centlore.domain.model

data class BackupSummary(
    val schemaVersion: Int,
    val exportedAtEpochMs: Long,
    val accountCount: Int,
    val eventCount: Int,
    val categoryCount: Int,
    val merchantProductCount: Int,
    val transactionCount: Int,
    val mediaFileCount: Int,
    val includeMedia: Boolean,
    val archiveSizeBytes: Long = 0L,
)

data class BackupLocalStats(
    val accountCount: Int = 0,
    val eventCount: Int = 0,
    val transactionCount: Int = 0,
    val mediaFileCount: Int = 0,
    val estimatedMediaBytes: Long = 0L,
)

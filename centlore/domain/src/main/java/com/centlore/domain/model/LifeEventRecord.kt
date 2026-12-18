package com.centlore.domain.model

data class LifeEventRecord(
    val id: String,
    val name: String,
    val isDefault: Boolean = false,
    val dateLocationSubtitle: String = "",
    val glyphKey: String = "SPARKLE_STAR",
    val toneKey: String = "PRIMARY_CONTAINER",
    val budgetCents: Long = 200_000L,
    val durationDays: Int = 30,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

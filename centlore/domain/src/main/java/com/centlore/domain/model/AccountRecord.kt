package com.centlore.domain.model

data class AccountRecord(
    val id: String,
    val name: String,
    val onboardingName: String = name,
    val subtitle: String = "",
    val glyphKey: String = "ALIPAY_CARD",
    val toneKey: String = "PRIMARY_CONTAINER",
    val balanceCents: Long = 0L,
    val onboardingBalanceCents: Long = balanceCents,
    val isCreditCard: Boolean = false,
    val showInOnboarding: Boolean = true,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

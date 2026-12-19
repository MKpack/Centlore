package com.centlore.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.centlore.domain.model.AccountRecord

@Entity(tableName = "accounts")
internal data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val onboardingName: String,
    val subtitle: String,
    val glyphKey: String,
    val toneKey: String,
    val balanceCents: Long,
    val onboardingBalanceCents: Long,
    val isCreditCard: Boolean = false,
    val showInOnboarding: Boolean,
    val sortOrder: Int,
    val createdAtEpochMs: Long,
)

internal fun AccountEntity.toDomain() = AccountRecord(
    id = id,
    name = name,
    onboardingName = onboardingName,
    subtitle = subtitle,
    glyphKey = glyphKey,
    toneKey = toneKey,
    balanceCents = balanceCents,
    onboardingBalanceCents = onboardingBalanceCents,
    isCreditCard = isCreditCard,
    showInOnboarding = showInOnboarding,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

internal fun AccountRecord.toEntity() = AccountEntity(
    id = id,
    name = name,
    onboardingName = onboardingName,
    subtitle = subtitle,
    glyphKey = glyphKey,
    toneKey = toneKey,
    balanceCents = balanceCents,
    onboardingBalanceCents = onboardingBalanceCents,
    isCreditCard = isCreditCard,
    showInOnboarding = showInOnboarding,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

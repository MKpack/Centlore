package com.centlore.domain.usecase

import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class ManageEventUseCase(
    private val ledgerDataRepository: LedgerDataRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    suspend fun createEvent(
        name: String,
        glyphKey: String = "SPARKLE_STAR",
        toneKey: String = "PRIMARY_CONTAINER",
        iconKind: String = "GLYPH",
        iconValue: String = "",
        startDateIso: String? = null,
        endDateIso: String? = null,
    ): String {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return "ev_default"
        val newId = "ev_user_${System.currentTimeMillis()}"
        val (safeStart, safeEnd) = normalizeDateRange(startDateIso, endDateIso)
        val durationDays = if (safeStart != null && safeEnd != null) {
            (ChronoUnit.DAYS.between(safeStart, safeEnd).toInt() + 1).coerceAtLeast(1)
        } else {
            30
        }
        val subtitle = if (safeStart != null && safeEnd != null) {
            "${safeStart.monthValue}.${safeStart.dayOfMonth} — ${safeEnd.monthValue}.${safeEnd.dayOfMonth}"
        } else {
            "长期事件"
        }
        ledgerDataRepository.upsertEvent(
            LifeEventRecord(
                id = newId,
                name = trimmed,
                isDefault = false,
                dateLocationSubtitle = subtitle,
                glyphKey = glyphKey,
                toneKey = toneKey,
                budgetCents = 200_000L,
                durationDays = durationDays,
                startDateIso = safeStart?.toString(),
                endDateIso = safeEnd?.toString(),
                iconKind = iconKind,
                iconValue = iconValue,
            ),
        )
        return newId
    }

    suspend fun updateEvent(
        eventId: String,
        name: String,
        glyphKey: String,
        toneKey: String,
        iconKind: String = "GLYPH",
        iconValue: String = "",
        startDateIso: String? = null,
        endDateIso: String? = null,
    ) {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return
        val existing = ledgerDataRepository.observeEvents().first().firstOrNull { it.id == eventId } ?: return
        val isDef = existing.isDefault
        val (safeStart, safeEnd) = if (isDef) null to null else normalizeDateRange(startDateIso, endDateIso)
        val durationDays = if (safeStart != null && safeEnd != null) {
            (ChronoUnit.DAYS.between(safeStart, safeEnd).toInt() + 1).coerceAtLeast(1)
        } else {
            existing.durationDays.coerceAtLeast(1)
        }
        val subtitle = when {
            isDef -> existing.dateLocationSubtitle
            safeStart != null && safeEnd != null -> "${safeStart.monthValue}.${safeStart.dayOfMonth} — ${safeEnd.monthValue}.${safeEnd.dayOfMonth}"
            else -> "长期事件"
        }
        if (isDef) {
            userPreferencesRepository.updateDefaultEventName(trimmed)
        }
        ledgerDataRepository.upsertEvent(
            LifeEventRecord(
                id = eventId,
                name = trimmed,
                isDefault = isDef,
                dateLocationSubtitle = subtitle,
                glyphKey = glyphKey,
                toneKey = toneKey,
                budgetCents = existing.budgetCents,
                durationDays = durationDays,
                startDateIso = safeStart?.toString(),
                endDateIso = safeEnd?.toString(),
                iconKind = iconKind,
                iconValue = iconValue,
            ),
        )
    }

    suspend fun updateDefaultEventName(name: String) {
        val trimmed = name.take(16)
        userPreferencesRepository.updateDefaultEventName(trimmed)
        ledgerDataRepository.updateDefaultEventName(trimmed)
    }

    suspend fun completeOnboarding(defaultEventName: String? = null) {
        val trimmedEvent = defaultEventName?.trim()?.take(16).orEmpty().ifEmpty { "我的日常" }
        userPreferencesRepository.updateDefaultEventName(trimmedEvent)
        ledgerDataRepository.upsertEvent(
            LifeEventRecord(
                id = "ev_default",
                name = trimmedEvent,
                isDefault = true,
                dateLocationSubtitle = "常驻生活事件 · 每日日常归档",
                glyphKey = "DAILY_JOURNAL",
                toneKey = "PRIMARY_CONTAINER",
                budgetCents = 500_000L,
                durationDays = 30,
            ),
        )
        userPreferencesRepository.setOnboardingCompleted(true)
    }

    suspend fun addCustomEventIcon(
        label: String,
        iconKind: String,
        iconValue: String,
        toneKey: String = "PRIMARY_CONTAINER",
    ) {
        val cleanVal = iconValue.trim()
        if (cleanVal.isEmpty()) return
        val existingSize = ledgerDataRepository.observeCustomEventIcons().first().size
        ledgerDataRepository.upsertCustomEventIcon(
            CustomEventIconRecord(
                id = "evicon_${System.currentTimeMillis()}",
                label = label.trim().take(8).ifEmpty { cleanVal.take(4) },
                iconKind = iconKind,
                iconValue = cleanVal,
                toneKey = toneKey,
                sortOrder = existingSize,
            ),
        )
    }

    suspend fun deleteCustomEventIcon(iconId: String) {
        ledgerDataRepository.deleteCustomEventIcon(iconId)
    }

    private fun normalizeDateRange(startIso: String?, endIso: String?): Pair<LocalDate?, LocalDate?> {
        val s = startIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val e = endIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return if (s != null && e != null) {
            if (e.isBefore(s)) e to s else s to e
        } else {
            null to null
        }
    }
}

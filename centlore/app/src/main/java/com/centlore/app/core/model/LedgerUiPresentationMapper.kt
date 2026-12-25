package com.centlore.app.core.model

import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.locale.CentloreLocaleManager
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.LedgerDomainSnapshot
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.QuickTemplateRecord
import com.centlore.domain.model.StandaloneEventPhotoRecord
import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

fun ObserveLedgerDomainSnapshotUseCase.observeLocalized(): Flow<LedgerDomainSnapshot> =
    combine(invoke(), CentloreLocaleManager.languageMode) { snap, _ -> snap }

data class StandaloneEventPhoto(
    val id: String,
    val eventId: String,
    val file: File,
    val isVideo: Boolean,
    val createdAtEpochMs: Long,
)

fun Map<String, List<StandaloneEventPhotoRecord>>.toUiStandaloneEventPhotos(): Map<String, List<StandaloneEventPhoto>> =
    mapValues { (_, list) ->
        list.map { rec ->
            StandaloneEventPhoto(
                id = rec.id,
                eventId = rec.eventId,
                file = File(rec.absolutePath),
                isVideo = rec.isVideo,
                createdAtEpochMs = rec.createdAtEpochMs,
            )
        }
    }

fun List<CustomEventIconRecord>.toUiCustomEventIcons(): List<CustomEventIconItem> =
    map { rec ->
        CustomEventIconItem(
            id = rec.id,
            label = rec.label,
            iconKind = rec.iconKind,
            iconValue = rec.iconValue,
            tone = runCatching { FlowerSemanticTone.valueOf(rec.toneKey) }
                .getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
        )
    }

fun ThemeConfigData.toUiThemeSettings(): CentloreThemeSettings =
    CentloreThemeSettings(
        appearanceMode = runCatching { AppearanceMode.valueOf(appearanceModeKey) }
            .getOrDefault(AppearanceMode.LIGHT),
        preset = runCatching { CentlorePalettePreset.valueOf(presetKey) }
            .getOrDefault(CentlorePalettePreset.NORDIC_TEAL),
        useCustomSeed = useCustomSeed,
        customHue = customHue,
        useDynamicColor = useDynamicColor,
    )

fun formatPhotoDateTimeLabel(epochMs: Long): String {
    val dt = runCatching {
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
    }.getOrElse { LocalDateTime.now() }
    return String.format(
        Locale.getDefault(),
        "%d年%d月%d日 %02d:%02d",
        dt.year,
        dt.monthValue,
        dt.dayOfMonth,
        dt.hour,
        dt.minute,
    )
}

fun formatPhotoCompactTimestamp(epochMs: Long): String {
    val dt = runCatching {
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
    }.getOrElse { LocalDateTime.now() }
    val today = LocalDate.now()
    return when {
        dt.toLocalDate() == today ->
            String.format(Locale.getDefault(), "%02d:%02d", dt.hour, dt.minute)
        dt.year == today.year ->
            String.format(Locale.getDefault(), "%02d.%02d %02d:%02d", dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute)
        else ->
            String.format(Locale.getDefault(), "%02d.%02d.%02d %02d:%02d", dt.year % 100, dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute)
    }
}

fun formatPhotoEpochDateLabel(epochMs: Long): String = formatPhotoDateTimeLabel(epochMs)

fun formatTransactionDateTimeLabel(timestampEpochMs: Long, fallbackLabel: String = ""): String {
    if (timestampEpochMs <= 0L) return fallbackLabel
    val dt = runCatching {
        Instant.ofEpochMilli(timestampEpochMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
    }.getOrNull() ?: return fallbackLabel
    val today = LocalDate.now()
    return when {
        dt.toLocalDate() == today ->
            String.format(Locale.getDefault(), "%02d:%02d", dt.hour, dt.minute)
        dt.year == today.year ->
            String.format(Locale.getDefault(), "%d月%d日 %02d:%02d", dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute)
        else ->
            String.format(Locale.getDefault(), "%d.%d.%d %02d:%02d", dt.year, dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute)
    }
}

data class LedgerSnapshot(
    val userProfile: UserProfile = UserProfile(),
    val defaultEventName: String = "我的日常",
    val pendingLiabilityCents: Long = 0L,
    val accounts: List<Account> = emptyList(),
    val events: List<LifeEvent> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val quickTemplates: List<QuickTemplateItem> = emptyList(),
    val memoryStories: List<MemoryStoryItem> = emptyList(),
) {
    val totalAssetsCents: Long
        get() = accounts.sumOf { it.currentBalanceCents }

    val creditLiabilityCents: Long
        get() = accounts.filter { it.isCreditCard && it.currentBalanceCents < 0L }
            .sumOf { -it.currentBalanceCents }

    val netWorthCents: Long
        get() = totalAssetsCents

    val onboardingTotalCents: Long
        get() = accounts.filter { it.showInOnboarding && it.trackBalance }.sumOf { it.onboardingBalanceCents }

    val trackedOnboardingCount: Int
        get() = accounts.count { it.showInOnboarding && it.trackBalance }

    val monthlyExpenseCents: Long
        get() = transactions
            .filter { it.inCurrentMonth && it.kind == TransactionKind.EXPENSE }
            .sumOf { it.amountCents }

    val monthlyIncomeCents: Long
        get() = transactions
            .filter { it.inCurrentMonth && it.kind == TransactionKind.INCOME }
            .sumOf { it.amountCents }

    val totalExpenseCents: Long
        get() = transactions
            .filter { it.kind == TransactionKind.EXPENSE }
            .sumOf { it.amountCents }

    val totalIncomeCents: Long
        get() = transactions
            .filter { it.kind == TransactionKind.INCOME }
            .sumOf { it.amountCents }

    val monthlyBalanceCents: Long
        get() = monthlyIncomeCents - monthlyExpenseCents

    val monthlyTxCount: Int
        get() = transactions.count { it.inCurrentMonth }

    val todayTransactions: List<Transaction>
        get() = transactions.filter { it.isToday }

    val todayExpenseCents: Long
        get() = todayTransactions
            .filter { it.kind == TransactionKind.EXPENSE }
            .sumOf { it.amountCents }

    val resolvedEvents: List<LifeEvent>
        get() = events.map { ev ->
            if (ev.isDefault) {
                ev.copy(name = defaultEventName.trim().ifEmpty { "我的日常" })
            } else {
                ev
            }
        }
}

fun LedgerDomainSnapshot.toUiSnapshot(drafts: Map<String, String> = emptyMap()): LedgerSnapshot =
    mapToLedgerSnapshot(
        accounts = accounts,
        events = events,
        transactions = transactions,
        allItems = allItems,
        allCategories = categories,
        quickTemplateRecords = quickTemplates,
        profile = userProfile,
        drafts = drafts,
    )

internal fun mapToLedgerSnapshot(
    accounts: List<AccountRecord>,
    events: List<LifeEventRecord>,
    transactions: List<TransactionRecord>,
    allItems: List<TransactionItemRecord>,
    allCategories: List<CategoryRecord>,
    quickTemplateRecords: List<QuickTemplateRecord>,
    profile: UserProfileData,
    drafts: Map<String, String>,
): LedgerSnapshot {
    val eventNameById = events.associate { it.id to it.name }
    val defaultEventIds = events.filter { it.isDefault }.map { it.id }.toSet()
    val itemsByTx = allItems.groupBy { it.transactionId }
    val categoryById = allCategories.associateBy { it.id }

    val today = LocalDate.now()
    val uiTransactions = transactions.map { tx ->
        val catRec = categoryById[tx.categoryId]
        val parentCatName = catRec?.parentId
            ?.takeIf { it.isNotBlank() }
            ?.let { pid -> categoryById[pid]?.name }
            .orEmpty()
        val txDate = if (tx.timestampEpochMs > 0L) {
            runCatching {
                Instant.ofEpochMilli(tx.timestampEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
            }.getOrNull()
        } else {
            null
        }
        val resolvedIsToday = txDate?.let { it == today } ?: tx.isToday
        val resolvedInCurrentMonth = txDate?.let {
            it.year == today.year && it.monthValue == today.monthValue
        } ?: tx.inCurrentMonth
        val resolvedKind = when (tx.kind) {
            DomainTransactionKind.INCOME -> TransactionKind.INCOME
            DomainTransactionKind.TRANSFER -> TransactionKind.TRANSFER
            DomainTransactionKind.EXPENSE -> TransactionKind.EXPENSE
        }
        val localizedCatName = PresetTextLocalizer.categoryName(tx.categoryId, tx.categoryName)
        val localizedParentCatName = PresetTextLocalizer.categoryName(catRec?.parentId, parentCatName)
        val localizedTitle = PresetTextLocalizer.categoryName(tx.categoryId, tx.title)
        val localizedStatsGroup = PresetTextLocalizer.statsGroup(
            catRec?.statsGroup?.takeIf { it.isNotBlank() } ?: tx.statsGroup,
        )
        Transaction(
            id = tx.id,
            title = localizedTitle,
            kind = resolvedKind,
            categoryName = localizedCatName,
            parentCategoryName = localizedParentCatName,
            statsGroup = localizedStatsGroup,
            glyph = runCatching { GlyphKind.valueOf(tx.glyphKey) }.getOrDefault(GlyphKind.COFFEE),
            tone = runCatching { FlowerSemanticTone.valueOf(tx.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
            accountName = tx.accountName,
            eventId = tx.eventId,
            eventBadgeLabel = if (tx.eventId !in defaultEventIds) eventNameById[tx.eventId] else null,
            amountCents = tx.amountCents,
            timestampEpochMs = tx.timestampEpochMs,
            timeOrDateLabel = tx.timeOrDateLabel,
            dateGroupLabel = PresetTextLocalizer.dateGroupLabel(tx.dateGroupLabel),
            isToday = resolvedIsToday,
            inCurrentMonth = resolvedInCurrentMonth,
            note = tx.note,
            categoryId = tx.categoryId,
            stickerKind = tx.stickerKind,
            stickerValue = tx.stickerValue,
            items = itemsByTx[tx.id].orEmpty(),
        )
    }

    val uiAccounts = accounts.map { acc ->
        val draft = drafts[acc.id]
        val rawInput = draft ?: formatCentsPlain(acc.onboardingBalanceCents)
        val delta = acc.balanceCents - parseRawToCents(rawInput)
        val resolvedGlyph = when {
            acc.id == "cmb" && acc.glyphKey == "BANK_HALL" -> GlyphKind.BANK_CMB
            else -> runCatching { GlyphKind.valueOf(acc.glyphKey) }.getOrDefault(GlyphKind.ALIPAY_CARD)
        }
        Account(
            id = acc.id,
            onboardingName = if (acc.id == "wechat") "微信支付" else acc.onboardingName,
            profileName = acc.name,
            subtitle = acc.subtitle,
            glyph = resolvedGlyph,
            tone = runCatching { FlowerSemanticTone.valueOf(acc.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
            onboardingRawInput = rawInput,
            profileBaseDeltaCents = delta,
            isCreditCard = acc.isCreditCard,
            showInOnboarding = acc.showInOnboarding,
            trackBalance = true,
        )
    }

    val currentMonthTotalDays = YearMonth.now().lengthOfMonth()
    val uiEvents = events.map { ev ->
        val evTxs = uiTransactions.filter { it.eventId == ev.id }
        val spend = evTxs.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amountCents }
        val startD = ev.startDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val endD = ev.endDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val hasRange = startD != null && endD != null
        val rangeShort = when {
            ev.isDefault -> PresetTextLocalizer.eventRangeLabel("本月常驻")
            hasRange -> "${startD!!.monthValue}.${startD.dayOfMonth} — ${endD!!.monthValue}.${endD.dayOfMonth}"
            else -> PresetTextLocalizer.eventRangeLabel("长期")
        }
        val typeLbl = when {
            ev.isDefault -> PresetTextLocalizer.eventRangeLabel("默认常驻")
            hasRange -> rangeShort
            else -> PresetTextLocalizer.eventRangeLabel("长期事件")
        }
        val grad = if (ev.isDefault) 0xFFCBEBE6L to 0xFFE1F3EFL else 0xFF3E6F6CL to 0xFF83A096L
        val duration = when {
            ev.isDefault -> currentMonthTotalDays
            hasRange -> (ChronoUnit.DAYS.between(startD, endD).toInt() + 1).coerceAtLeast(1)
            else -> ev.durationDays.coerceAtLeast(1)
        }
        val elapsed = when {
            ev.isDefault -> today.dayOfMonth
            hasRange -> when {
                today.isBefore(startD) -> 0
                today.isAfter(endD) -> duration
                else -> (ChronoUnit.DAYS.between(startD, today).toInt() + 1).coerceIn(1, duration)
            }
            else -> 1.coerceAtMost(duration)
        }
        LifeEvent(
            id = ev.id,
            name = ev.name,
            isDefault = ev.isDefault,
            dateLocationSubtitle = ev.dateLocationSubtitle,
            glyph = runCatching { GlyphKind.valueOf(ev.glyphKey) }.getOrDefault(
                if (ev.isDefault) GlyphKind.DAILY_JOURNAL else GlyphKind.SPARKLE_STAR,
            ),
            tone = runCatching { FlowerSemanticTone.valueOf(ev.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
            budgetCents = ev.budgetCents,
            durationDays = duration,
            displayTxCount = evTxs.size,
            spendCents = spend,
            eventTransactions = evTxs,
            eventTypeLabel = typeLbl,
            dateRangeShort = rangeShort,
            photoCount = 0,
            coverGradientHex = grad,
            elapsedDays = elapsed,
            startDateIso = ev.startDateIso,
            endDateIso = ev.endDateIso,
            iconKind = ev.iconKind,
            iconValue = ev.iconValue,
        )
    }

    val realRecordedDays = uiTransactions
        .map { it.dateGroupLabel }
        .filter { it.isNotBlank() }
        .distinct()
        .size
        .coerceAtLeast(if (profile.onboardingCompleted) 1 else 0)

    val resolvedQuickTemplates = quickTemplateRecords.map { rec ->
        val parentLabel = resolveTemplateParentCategoryLabel(
            allCategories = allCategories,
            categoryName = rec.categoryName,
            stickerKind = rec.stickerKind,
            stickerValue = rec.stickerValue,
        )
        QuickTemplateItem(
            id = rec.id,
            title = rec.title,
            subtitle = if (rec.accountName.isNotBlank()) "$parentLabel · ${rec.accountName}" else parentLabel,
            categoryName = rec.categoryName,
            accountName = rec.accountName,
            amountCents = rec.amountCents,
            glyph = runCatching { GlyphKind.valueOf(rec.glyphKey) }.getOrDefault(GlyphKind.DINING_BOWL),
            tone = runCatching { FlowerSemanticTone.valueOf(rec.toneKey) }.getOrDefault(FlowerSemanticTone.DINING),
            stickerKind = rec.stickerKind,
            stickerValue = rec.stickerValue,
        )
    }

    return LedgerSnapshot(
        userProfile = UserProfile(
            nickname = profile.nickname,
            avatarUri = profile.avatarUri,
            recordedDays = realRecordedDays,
        ),
        defaultEventName = profile.defaultEventName,
        pendingLiabilityCents = profile.pendingLiabilityCents,
        accounts = uiAccounts,
        events = uiEvents,
        transactions = uiTransactions,
        quickTemplates = resolvedQuickTemplates,
        memoryStories = emptyList(),
    )
}

internal fun resolveTemplateParentCategoryLabel(
    allCategories: List<CategoryRecord>,
    categoryName: String,
    stickerKind: String,
    stickerValue: String,
): String {
    val matched = if (stickerKind != "GLYPH" && stickerValue.isNotBlank()) {
        allCategories.firstOrNull { !it.isArchived && it.stickerValue == stickerValue }
            ?: allCategories.firstOrNull { it.stickerValue == stickerValue }
    } else {
        null
    } ?: allCategories.firstOrNull { !it.isArchived && it.name == categoryName }
        ?: allCategories.firstOrNull { it.name == categoryName }

    val parent = matched?.parentId
        ?.takeIf { it.isNotBlank() }
        ?.let { pid -> allCategories.firstOrNull { it.id == pid } }

    return parent?.name ?: matched?.name ?: categoryName
}

private fun parseRawToCents(raw: String): Long {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty() || cleaned == "." || cleaned == "-" || cleaned == "-.") return 0L
    return runCatching { BigDecimal(cleaned).movePointRight(2).toLong() }.getOrDefault(0L)
}

private fun formatCentsPlain(cents: Long): String {
    val isNeg = cents < 0L
    val absCents = kotlin.math.abs(cents)
    val whole = absCents / 100L
    val dec = absCents % 100L
    val body = when {
        dec == 0L -> whole.toString()
        dec % 10L == 0L -> "$whole.${dec / 10L}"
        else -> String.format(Locale.US, "%d.%02d", whole, dec)
    }
    return if (isNeg && absCents > 0L) "-$body" else body
}

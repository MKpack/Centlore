package com.centlore.app.core.data

import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.MemoryStoryItem
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.UserProfile
import com.centlore.data.di.CentloreDataContainer
import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.model.UserProfileData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Locale

data class LedgerSnapshot(
    val userProfile: UserProfile = UserProfile(),
    val defaultEventName: String = "我的日常",
    val monthlyBudgetCents: Long = 500_000L,
    val baseMonthRecordCount: Int = 32,
    val historicalRecordCount: Int = 332,
    val pendingLiabilityCents: Long = 0L,
    val accounts: List<Account> = seedPreviewAccounts(),
    val events: List<LifeEvent> = seedPreviewEvents(),
    val transactions: List<Transaction> = seedPreviewTransactions(),
    val quickTemplates: List<QuickTemplateItem> = defaultQuickTemplates(),
    val memoryStories: List<MemoryStoryItem> = defaultMemoryStories(),
) {
    val onboardingTotalCents: Long
        get() = accounts.filter { it.showInOnboarding }.sumOf { it.onboardingBalanceCents }

    // 总资产 = 全部账户余额之和（信用卡欠款为负，自动扣减）
    val totalAssetsCents: Long
        get() = accounts.sumOf { it.currentBalanceCents }

    val creditLiabilityCents: Long
        get() = accounts.filter { it.currentBalanceCents < 0L }.sumOf { kotlin.math.abs(it.currentBalanceCents) }

    val netWorthCents: Long
        get() = totalAssetsCents

    val monthlyExpenseCents: Long
        get() = transactions
            .filter { it.inCurrentMonth && it.kind == TransactionKind.EXPENSE }
            .sumOf { it.amountCents }

    val monthlyIncomeCents: Long
        get() = transactions
            .filter { it.inCurrentMonth && it.kind == TransactionKind.INCOME }
            .sumOf { it.amountCents }

    val monthlyBalanceCents: Long
        get() = monthlyIncomeCents - monthlyExpenseCents

    val monthlyBudgetProgress: Float
        get() = if (monthlyBudgetCents > 0L) {
            (monthlyExpenseCents.toFloat() / monthlyBudgetCents.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val monthlyBudgetPercent: Int
        get() = if (monthlyBudgetCents > 0L) {
            ((monthlyExpenseCents * 100L) / monthlyBudgetCents).toInt()
        } else {
            0
        }

    val monthlyTxCount: Int
        get() = baseMonthRecordCount + transactions.count { it.inCurrentMonth }

    val totalRecordedTxCount: Int
        get() = historicalRecordCount + transactions.count { it.inCurrentMonth }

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

// 单一数据源（SSOT）响应式门面：所有读写均直连 :domain 仓库接口与加密 Room / DataStore Flow
object LedgerRepository {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var container: CentloreDataContainer? = null

    private val onboardingInputDrafts = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _snapshot = MutableStateFlow(LedgerSnapshot())
    val snapshot: StateFlow<LedgerSnapshot> = _snapshot.asStateFlow()

    private val _themeSettings = MutableStateFlow(CentloreThemeSettings())
    val themeSettings: StateFlow<CentloreThemeSettings> = _themeSettings.asStateFlow()

    private val _currencyCode = MutableStateFlow("CNY")
    val currencyCode: StateFlow<String> = _currencyCode.asStateFlow()

    // null 表示启动时 DataStore 尚未完成首次读取；读取完成后变为 true/false，防止冷启动闪现欢迎页
    private val _onboardingCompleted = MutableStateFlow<Boolean?>(null)
    val onboardingCompleted: StateFlow<Boolean?> = _onboardingCompleted.asStateFlow()

    private val _startupReady = MutableStateFlow(false)
    val startupReady: StateFlow<Boolean> = _startupReady.asStateFlow()

    fun setCurrencyCode(code: String) {
        _currencyCode.value = code
        container?.let { c ->
            ioScope.launch { c.userPreferencesRepository.updateCurrencyCode(code) }
        }
    }

    fun completeOnboarding(defaultEventName: String? = null) {
        val trimmedEvent = defaultEventName?.trim()?.take(16)
        if (!trimmedEvent.isNullOrEmpty()) {
            _snapshot.update { it.copy(defaultEventName = trimmedEvent) }
        }
        _onboardingCompleted.value = true
        container?.let { c ->
            ioScope.launch {
                if (!trimmedEvent.isNullOrEmpty()) {
                    c.userPreferencesRepository.updateDefaultEventName(trimmedEvent)
                    c.ledgerRepository.updateDefaultEventName(trimmedEvent)
                }
                c.userPreferencesRepository.setOnboardingCompleted(true)
            }
        }
    }

    fun bindPersistence(dataContainer: CentloreDataContainer) {
        if (container != null) return
        container = dataContainer

        ioScope.launch {
            dataContainer.ledgerRepository.seedInitialDataIfEmpty()
        }

        // 实时订阅 DataStore 主题配置与首次启动完成状态（统一等待首帧就绪，避免闪屏或错跳）
        ioScope.launch {
            combine(
                dataContainer.userPreferencesRepository.observeThemeConfig(),
                dataContainer.userPreferencesRepository.observeUserProfile(),
            ) { cfg, profile -> cfg to profile }.collect { (cfg, profile) ->
                _themeSettings.value = CentloreThemeSettings(
                    appearanceMode = runCatching { AppearanceMode.valueOf(cfg.appearanceModeKey) }
                        .getOrDefault(AppearanceMode.LIGHT),
                    preset = runCatching { CentlorePalettePreset.valueOf(cfg.presetKey) }
                        .getOrDefault(CentlorePalettePreset.NORDIC_TEAL),
                    useCustomSeed = cfg.useCustomSeed,
                    customHue = cfg.customHue,
                    useDynamicColor = cfg.useDynamicColor,
                )
                _currencyCode.value = profile.currencyCode
                _onboardingCompleted.value = profile.onboardingCompleted
                _startupReady.value = true
            }
        }

        // 实时合并 Room 账户/事件/流水 + DataStore 用户资料（唯一数据源）
        ioScope.launch {
            combine(
                dataContainer.ledgerRepository.observeAccounts(),
                dataContainer.ledgerRepository.observeEvents(),
                dataContainer.ledgerRepository.observeTransactions(),
                dataContainer.userPreferencesRepository.observeUserProfile(),
                onboardingInputDrafts,
            ) { accounts, events, transactions, profile, drafts ->
                mapToUiSnapshot(accounts, events, transactions, profile, drafts)
            }.collect { uiSnapshot ->
                _snapshot.value = uiSnapshot
            }
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        _themeSettings.update { it.copy(appearanceMode = mode) }
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateThemeConfig { it.copy(appearanceModeKey = mode.name) }
            }
        }
    }

    fun selectPalettePreset(preset: CentlorePalettePreset) {
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateThemeConfig {
                    it.copy(presetKey = preset.name, useCustomSeed = false, useDynamicColor = false)
                }
            }
        } ?: _themeSettings.update {
            it.copy(preset = preset, useCustomSeed = false, useDynamicColor = false)
        }
    }

    fun updateCustomHue(hue: Float) {
        val clamped = hue.coerceIn(0f, 360f)
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateThemeConfig {
                    it.copy(customHue = clamped, useCustomSeed = true, useDynamicColor = false)
                }
            }
        } ?: _themeSettings.update {
            it.copy(customHue = clamped, useCustomSeed = true, useDynamicColor = false)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateThemeConfig { it.copy(useDynamicColor = enabled) }
            }
        } ?: _themeSettings.update { it.copy(useDynamicColor = enabled) }
    }

    fun updateNickname(name: String) {
        val trimmed = name.take(50)
        _snapshot.update { it.copy(userProfile = it.userProfile.copy(nickname = trimmed)) }
        container?.let { c ->
            ioScope.launch { c.userPreferencesRepository.updateNickname(trimmed) }
        }
    }

    fun updateAvatarUri(uriString: String?) {
        container?.let { c ->
            ioScope.launch { c.userPreferencesRepository.updateAvatarUri(uriString) }
        } ?: _snapshot.update { it.copy(userProfile = it.userProfile.copy(avatarUri = uriString)) }
    }

    fun updateDefaultEventName(name: String) {
        val trimmed = name.take(16)
        _snapshot.update { it.copy(defaultEventName = trimmed) }
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateDefaultEventName(trimmed)
                c.ledgerRepository.updateDefaultEventName(trimmed)
            }
        }
    }

    fun updateAccountBalance(accountId: String, raw: String) {
        val cleaned = raw.replace(",", "")
        if (cleaned.isNotEmpty()) {
            val normalized = if (cleaned.startsWith(".")) "0$cleaned" else cleaned
            if (!Regex("^\\d{0,12}(\\.\\d{0,2})?$").matches(normalized)) return
        }
        onboardingInputDrafts.update { it + (accountId to cleaned) }
        val cents = parseRawToCents(cleaned)
        container?.let { c ->
            ioScope.launch { c.ledgerRepository.updateAccountBalance(accountId, cents) }
        }
    }

    fun addAccount(
        name: String,
        initialRawBalance: String,
        subtitle: String = "自定义账户",
        glyph: GlyphKind = GlyphKind.ALIPAY_CARD,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
        isCreditCard: Boolean = false,
    ) {
        val trimmed = name.trim()
        val cleaned = initialRawBalance.replace(",", "").trim()
        if (trimmed.isEmpty() || cleaned.isEmpty() || cleaned == "." || cleaned == "-") return
        val absCents = kotlin.math.abs(parseRawToCents(cleaned))
        val cents = if (isCreditCard && absCents > 0L) -absCents else parseRawToCents(cleaned)
        val draftValue = if (isCreditCard && absCents > 0L) {
            "-${cleaned.removePrefix("-")}"
        } else {
            cleaned.removePrefix("-")
        }
        val nextId = "acc_custom_${System.currentTimeMillis()}"
        onboardingInputDrafts.update { it + (nextId to draftValue) }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.upsertAccount(
                    AccountRecord(
                        id = nextId,
                        name = trimmed,
                        onboardingName = trimmed,
                        subtitle = subtitle.trim().ifEmpty { "自定义账户" },
                        glyphKey = glyph.name,
                        toneKey = tone.name,
                        balanceCents = cents,
                        onboardingBalanceCents = cents,
                        isCreditCard = isCreditCard,
                        showInOnboarding = true,
                        sortOrder = _snapshot.value.accounts.size,
                    ),
                )
            }
        }
    }

    fun updateAccount(
        accountId: String,
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean = false,
    ) {
        val trimmed = name.trim()
        val cleaned = initialRawBalance.replace(",", "").trim()
        if (trimmed.isEmpty() || cleaned.isEmpty() || cleaned == "." || cleaned == "-") return
        val absCents = kotlin.math.abs(parseRawToCents(cleaned))
        val cents = if (isCreditCard && absCents > 0L) -absCents else parseRawToCents(cleaned)
        val draftValue = if (isCreditCard && absCents > 0L) {
            "-${cleaned.removePrefix("-")}"
        } else {
            cleaned.removePrefix("-")
        }
        val existingIdx = _snapshot.value.accounts.indexOfFirst { it.id == accountId }.coerceAtLeast(0)
        onboardingInputDrafts.update { it + (accountId to draftValue) }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.upsertAccount(
                    AccountRecord(
                        id = accountId,
                        name = trimmed,
                        onboardingName = trimmed,
                        subtitle = subtitle.trim().ifEmpty { "自定义账户" },
                        glyphKey = glyph.name,
                        toneKey = tone.name,
                        balanceCents = cents,
                        onboardingBalanceCents = cents,
                        isCreditCard = isCreditCard,
                        showInOnboarding = true,
                        sortOrder = existingIdx,
                    ),
                )
            }
        }
    }

    fun reorderAccounts(orderedIds: List<String>) {
        if (orderedIds.size <= 1) return
        val orderMap = orderedIds.withIndex().associate { (idx, id) -> id to idx }
        _snapshot.update { cur ->
            val sorted = cur.accounts.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
            cur.copy(accounts = sorted)
        }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.reorderAccounts(orderedIds)
            }
        }
    }

    fun deleteAccount(accountId: String) {
        onboardingInputDrafts.update { it - accountId }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.deleteAccount(accountId)
            }
        } ?: _snapshot.update { cur ->
            cur.copy(accounts = cur.accounts.filterNot { it.id == accountId })
        }
    }

    fun observeTransactionItems(txId: String): Flow<List<TransactionItemRecord>> =
        container?.ledgerRepository?.observeTransactionItems(txId) ?: flowOf(emptyList())

    fun observeTransactionAttachments(txId: String): Flow<List<TransactionAttachmentRecord>> =
        container?.ledgerRepository?.observeTransactionAttachments(txId) ?: flowOf(emptyList())

    fun deleteTransaction(txId: String) {
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.deleteTransactionWithBalanceRollback(txId)
            }
        } ?: _snapshot.update { cur ->
            cur.copy(transactions = cur.transactions.filterNot { it.id == txId })
        }
    }

    fun createEvent(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "ev_grad_trip"
        val newId = "ev_user_${System.currentTimeMillis()}"
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.upsertEvent(
                    LifeEventRecord(
                        id = newId,
                        name = trimmed,
                        isDefault = false,
                        dateLocationSubtitle = "11月18日 — 进行中 · 生活记录",
                        glyphKey = GlyphKind.SPARKLE_STAR.name,
                        toneKey = FlowerSemanticTone.PRIMARY_CONTAINER.name,
                        budgetCents = 200_000L,
                        durationDays = 1,
                    ),
                )
            }
        }
        return newId
    }

    fun addTransaction(
        kind: TransactionKind,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        eventId: String,
        note: String,
    ) {
        if (amountCents <= 0L) return
        val matchedAccId = _snapshot.value.accounts.firstOrNull {
            it.profileName == accountName || it.onboardingName == accountName
        }?.id.orEmpty()
        val title = note.trim().ifEmpty { categoryName }
        val resolvedCategoryId = when {
            kind == TransactionKind.INCOME -> "cat_salary"
            categoryName == "餐饮" -> "cat_dining"
            categoryName in setOf("交通", "通勤") -> "cat_transit"
            categoryName == "购物" -> "cat_shopping"
            categoryName == "娱乐" -> "cat_leisure"
            categoryName == "居家" -> "cat_home"
            categoryName == "医疗" -> "cat_medical"
            categoryName == "人情" -> "cat_social"
            categoryName == "运动" -> "cat_fitness"
            categoryName == "数码" -> "cat_digital"
            else -> "cat_other"
        }
        container?.let { c ->
            ioScope.launch {
                c.recordTransactionUseCase(
                    TransactionRecord(
                        id = "tx_new_${System.currentTimeMillis()}",
                        title = title,
                        kind = if (kind == TransactionKind.INCOME) {
                            DomainTransactionKind.INCOME
                        } else {
                            DomainTransactionKind.EXPENSE
                        },
                        categoryId = resolvedCategoryId,
                        categoryName = if (kind == TransactionKind.INCOME) "收入" else categoryName,
                        statsGroup = "",
                        glyphKey = if (kind == TransactionKind.INCOME) GlyphKind.DOLLAR_INCOME.name else glyph.name,
                        toneKey = if (kind == TransactionKind.INCOME) FlowerSemanticTone.PRIMARY_CONTAINER.name else tone.name,
                        accountId = matchedAccId,
                        accountName = accountName,
                        eventId = eventId,
                        amountCents = amountCents,
                        timeOrDateLabel = "12:30",
                        dateGroupLabel = "今天 · 11月18日",
                        isToday = true,
                        inCurrentMonth = true,
                        note = note.trim(),
                    ),
                )
            }
        }
    }

    private fun mapToUiSnapshot(
        accounts: List<AccountRecord>,
        events: List<LifeEventRecord>,
        transactions: List<TransactionRecord>,
        profile: UserProfileData,
        drafts: Map<String, String>,
    ): LedgerSnapshot {
        val eventNameById = events.associate { it.id to it.name }
        val defaultEventIds = events.filter { it.isDefault }.map { it.id }.toSet()

        val uiTransactions = transactions.map { tx ->
            Transaction(
                id = tx.id,
                title = tx.title,
                kind = if (tx.kind == DomainTransactionKind.INCOME) TransactionKind.INCOME else TransactionKind.EXPENSE,
                categoryName = tx.categoryName,
                statsGroup = tx.statsGroup,
                glyph = runCatching { GlyphKind.valueOf(tx.glyphKey) }.getOrDefault(GlyphKind.COFFEE),
                tone = runCatching { FlowerSemanticTone.valueOf(tx.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
                accountName = tx.accountName,
                eventId = tx.eventId,
                eventBadgeLabel = if (tx.eventId !in defaultEventIds) eventNameById[tx.eventId] else null,
                amountCents = tx.amountCents,
                timeOrDateLabel = tx.timeOrDateLabel,
                dateGroupLabel = tx.dateGroupLabel,
                isToday = tx.isToday,
                inCurrentMonth = tx.inCurrentMonth,
                note = tx.note,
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

        val uiEvents = events.map { ev ->
            val evTxs = uiTransactions.filter { it.eventId == ev.id }
            val spend = evTxs.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amountCents }
            val extraCount = when (ev.id) {
                "ev_default" -> 32
                "ev_grad_trip" -> 2
                "ev_fitness" -> 3
                "ev_pc" -> 5
                "ev_nanjing" -> 2
                else -> 0
            }
            val (typeLbl, rangeShort, photos, grad) = when (ev.id) {
                "ev_default" -> Quad("默认常驻", "本月常驻", 34, 0xFFCBEBE6L to 0xFFE1F3EFL)
                "ev_grad_trip" -> Quad("阶段性事件", "10.18 — 10.24", 18, 0xFF1F5356L to 0xFF8CA08AL)
                "ev_fitness" -> Quad("长期主题", "9.01 — 进行中", 12, 0xFFFCE2D8L to 0xFFFAD3C4L)
                "ev_pc" -> Quad("阶段性事件", "10.02 — 10.15", 6, 0xFFFAE6C2L to 0xFFF5D8A8L)
                "ev_nanjing" -> Quad("11.15 — 11.17", "11.15 — 11.17", 9, 0xFF3E6F6CL to 0xFF83A096L)
                else -> Quad("阶段性事件", "进行中", 3, 0xFF3E6F6CL to 0xFF83A096L)
            }
            val elapsed = when (ev.id) {
                "ev_default" -> 18
                "ev_nanjing" -> 2
                "ev_grad_trip" -> ev.durationDays
                "ev_fitness" -> 18
                "ev_pc" -> ev.durationDays
                else -> 1.coerceAtMost(ev.durationDays.coerceAtLeast(1))
            }
            LifeEvent(
                id = ev.id,
                name = ev.name,
                isDefault = ev.isDefault,
                dateLocationSubtitle = ev.dateLocationSubtitle,
                glyph = if (ev.isDefault) {
                    GlyphKind.DAILY_JOURNAL
                } else {
                    runCatching { GlyphKind.valueOf(ev.glyphKey) }.getOrDefault(GlyphKind.DAILY_JOURNAL)
                },
                tone = runCatching { FlowerSemanticTone.valueOf(ev.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
                budgetCents = ev.budgetCents,
                durationDays = ev.durationDays,
                displayTxCount = evTxs.size + extraCount,
                spendCents = spend,
                eventTransactions = evTxs,
                eventTypeLabel = typeLbl,
                dateRangeShort = rangeShort,
                photoCount = photos,
                coverGradientHex = grad,
                elapsedDays = elapsed,
            )
        }

        return LedgerSnapshot(
            userProfile = UserProfile(
                nickname = profile.nickname,
                avatarUri = profile.avatarUri,
                recordedDays = profile.recordedDays,
            ),
            defaultEventName = profile.defaultEventName,
            monthlyBudgetCents = profile.monthlyBudgetCents,
            pendingLiabilityCents = profile.pendingLiabilityCents,
            accounts = uiAccounts,
            events = uiEvents,
            transactions = uiTransactions,
        )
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
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private fun defaultQuickTemplates(): List<QuickTemplateItem> = listOf(
    QuickTemplateItem("tpl_subway", "地铁通勤", "微信 · 我的日常", "交通", "微信支付", 400L, GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT),
    QuickTemplateItem("tpl_coffee", "早咖冰美式", "微信 · 我的日常", "餐饮", "微信支付", 1_500L, GlyphKind.COFFEE, FlowerSemanticTone.DINING),
    QuickTemplateItem("tpl_lunch", "食堂午饭", "支付宝 · 我的日常", "餐饮", "支付宝", 1_800L, GlyphKind.SALAD_BASKET, FlowerSemanticTone.SALAD_WECHAT),
)

private fun defaultMemoryStories(): List<MemoryStoryItem> = listOf(
    MemoryStoryItem(
        id = "mem_1",
        dateBig = "11.16",
        dateLocationMeta = "2026 · 南京玄武湖",
        monthTickLabel = "11月 · 16日",
        title = "老门东盐水鸭与秦淮晚风",
        storyQuote = "「逛完玄武湖正好赶上日落，湖面泛着暖金色，晚风吹得特别舒服。」",
        eventId = "ev_grad_trip",
        eventName = "南京周末游",
        amountCents = 16_800L,
        mediaBadge = "3 张影像 · 0:14",
        gradientColors = listOf(0xFF2B595CL, 0xFF6B8A7EL, 0xFF1A2928L),
    ),
    MemoryStoryItem(
        id = "mem_2",
        dateBig = "10.20",
        dateLocationMeta = "2026 · 大理古城",
        monthTickLabel = "10月 · 20日",
        title = "洱海边野生菌火锅聚餐",
        storyQuote = "「下了苍山饥肠辘辘，一锅热腾腾的土鸡菌汤，大家聊到深夜。」",
        eventId = "ev_grad_trip",
        eventName = "毕业旅行",
        amountCents = 31_800L,
        mediaBadge = "5 张影像",
        gradientColors = listOf(0xFF456358L, 0xFFA47A5BL, 0xFF1F2724L),
    ),
    MemoryStoryItem(
        id = "mem_3",
        dateBig = "10.12",
        dateLocationMeta = "2026 · 书房桌面",
        monthTickLabel = "10月 · 12日",
        title = "ITX 主机一次点亮",
        storyQuote = "「理线折腾了三个小时，按下开机键风扇转起来的那一刻太治愈了。」",
        eventId = "ev_pc",
        eventName = "组装电脑",
        amountCents = 174_000L,
        mediaBadge = "2 张影像",
        gradientColors = listOf(0xFF3E4C62L, 0xFF8B7356L, 0xFF191F24L),
    ),
    MemoryStoryItem(
        id = "mem_4",
        dateBig = "09.18",
        dateLocationMeta = "2026 · 城市公园",
        monthTickLabel = "9月 · 18日",
        title = "晨跑 5 公里后的第一杯冰美式",
        storyQuote = "「坚持打卡第三周，配速稳进了六分以内。」",
        eventId = "ev_fitness",
        eventName = "健身计划",
        amountCents = 1_650L,
        mediaBadge = "1 张影像",
        gradientColors = listOf(0xFF2E5C53L, 0xFF7FA393L, 0xFF162421L),
    ),
)

// 仅用于 Compose @Preview 预览时的离线占位数据，运行时完全由 Room + DataStore 驱动
private fun seedPreviewAccounts(): List<Account> = emptyList()

private fun seedPreviewEvents(): List<LifeEvent> = listOf(
    LifeEvent("ev_default", "我的日常", true, "常驻生活事件 · 每日日常归档", GlyphKind.DAILY_JOURNAL, FlowerSemanticTone.PRIMARY_CONTAINER, 500_000L, 30, 42, 342_850L),
    LifeEvent("ev_grad_trip", "毕业旅行", false, "10月18日 — 10月24日 · 大理 & 丽江", GlyphKind.PLANE, FlowerSemanticTone.TRANSIT, 320_000L, 7, 6, 268_000L),
    LifeEvent("ev_fitness", "健身计划", false, "9月01日 — 进行中 · 力量与体能训练", GlyphKind.FITNESS_DUMBBELL, FlowerSemanticTone.FITNESS_BANK, 150_000L, 30, 5, 89_000L),
    LifeEvent("ev_pc", "组装电脑", false, "10月02日 — 10月15日 · ITX 桌面主机", GlyphKind.MONITOR_PC, FlowerSemanticTone.SHOPPING_AMBER, 700_000L, 14, 7, 642_000L),
)

private fun seedPreviewTransactions(): List<Transaction> = listOf(
    Transaction("tx_1", "瑞幸冰美式", TransactionKind.EXPENSE, "餐饮", "餐饮美食", GlyphKind.COFFEE, FlowerSemanticTone.DINING, "微信支付", "ev_default", null, 1_650L, "09:18", "今天 · 11月18日", isToday = true),
    Transaction("tx_2", "地铁通勤", TransactionKind.EXPENSE, "交通", "交通出行", GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT, "支付宝", "ev_default", null, 400L, "08:42", "今天 · 11月18日", isToday = true),
    Transaction("tx_3", "轻食鸡肉沙拉", TransactionKind.EXPENSE, "餐饮", "餐饮美食", GlyphKind.SALAD_BASKET, FlowerSemanticTone.SALAD_WECHAT, "微信支付", "ev_default", null, 2_400L, "12:15", "今天 · 11月18日", isToday = true),
)

package com.centlore.app.core.data

import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryNodeType
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.QuickTemplateRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.RecordTransactionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

// 应用级响应式账本状态协调器（Hilt @Singleton，彻底替代旧全局 object LedgerRepository）：
// - 纯通过构造注入 :domain 仓储接口与 UseCase
// - 全部集合型扩展数据（分类、门店商品、快捷模板、自定义事件图标）直连 Room 9 表
// - 所有核心写操作提供 suspend 版本，消除异步外键竞态（修复购物清单保存丢失 Bug）
@Singleton
class CentloreLedgerStore @Inject constructor(
    private val ledgerDataRepository: LedgerDataRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val recordTransactionUseCase: RecordTransactionUseCase,
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val onboardingInputDrafts = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _snapshot = MutableStateFlow(LedgerSnapshot())
    val snapshot: StateFlow<LedgerSnapshot> = _snapshot.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryRecord>>(emptyList())
    val categories: StateFlow<List<CategoryRecord>> = _categories.asStateFlow()

    private val _merchantProducts = MutableStateFlow<List<MerchantProductRecord>>(emptyList())
    val merchantProducts: StateFlow<List<MerchantProductRecord>> = _merchantProducts.asStateFlow()

    private val _allTransactionAttachments = MutableStateFlow<List<TransactionAttachmentRecord>>(emptyList())
    val allTransactionAttachments: StateFlow<List<TransactionAttachmentRecord>> = _allTransactionAttachments.asStateFlow()

    private val _customEventIcons = MutableStateFlow<List<CustomEventIconItem>>(emptyList())
    val customEventIcons: StateFlow<List<CustomEventIconItem>> = _customEventIcons.asStateFlow()

    private val _themeSettings = MutableStateFlow(CentloreThemeSettings())
    val themeSettings: StateFlow<CentloreThemeSettings> = _themeSettings.asStateFlow()

    private val _currencyCode = MutableStateFlow("CNY")
    val currencyCode: StateFlow<String> = _currencyCode.asStateFlow()

    private val _hideAssetsByDefault = MutableStateFlow(true)
    val hideAssetsByDefault: StateFlow<Boolean> = _hideAssetsByDefault.asStateFlow()

    private val _hideMonthlyExpenseByDefault = MutableStateFlow(false)
    val hideMonthlyExpenseByDefault: StateFlow<Boolean> = _hideMonthlyExpenseByDefault.asStateFlow()

    private val _quickTemplateRecords = MutableStateFlow<List<QuickTemplateRecord>>(emptyList())

    init {
        startObserving()
    }

    private fun startObserving() {
        // 1) 订阅 DataStore 单值轻量偏好与主题配置
        ioScope.launch {
            combine(
                userPreferencesRepository.observeThemeConfig(),
                userPreferencesRepository.observeUserProfile(),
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
                _hideAssetsByDefault.value = profile.hideAssetsByDefault
                _hideMonthlyExpenseByDefault.value = profile.hideMonthlyExpenseByDefault
            }
        }

        // 2) 未登录时仅执行一次预置分类与门店单品写入；已登录绝不覆盖或补插用户删改过的内容
        ioScope.launch {
            val alreadyLoggedIn = userPreferencesRepository
                .observeUserProfile()
                .first()
                .onboardingCompleted
            if (!alreadyLoggedIn) {
                ledgerDataRepository.seedInitialDataIfEmpty()
            }

            launch {
                ledgerDataRepository.observeCategories(includeArchived = false).collect { list ->
                    _categories.value = list
                }
            }

            launch {
                ledgerDataRepository.observeAllMerchantProducts(includeArchived = false).collect { list ->
                    _merchantProducts.value = list
                }
            }

            launch {
                ledgerDataRepository.observeAllTransactionAttachments().collect { list ->
                    _allTransactionAttachments.value = list
                }
            }

            launch {
                ledgerDataRepository.observeQuickTemplates().collect { list ->
                    _quickTemplateRecords.value = list
                }
            }

            launch {
                ledgerDataRepository.observeCustomEventIcons().collect { list ->
                    _customEventIcons.value = list.map { rec ->
                        CustomEventIconItem(
                            id = rec.id,
                            label = rec.label,
                            iconKind = rec.iconKind,
                            iconValue = rec.iconValue,
                            tone = runCatching { FlowerSemanticTone.valueOf(rec.toneKey) }
                                .getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
                        )
                    }
                }
            }

            val coreRoomFlow = combine(
                ledgerDataRepository.observeAccounts(),
                ledgerDataRepository.observeEvents(),
                ledgerDataRepository.observeTransactions(),
                ledgerDataRepository.observeAllTransactionItems(),
            ) { accounts, events, transactions, allItems ->
                RoomCoreBundle(accounts, events, transactions, allItems)
            }
            combine(
                coreRoomFlow,
                userPreferencesRepository.observeUserProfile(),
                _categories,
                _quickTemplateRecords,
                onboardingInputDrafts,
            ) { room, profile, allCats, quickTpls, drafts ->
                mapToLedgerSnapshot(
                    accounts = room.accounts,
                    events = room.events,
                    transactions = room.transactions,
                    allItems = room.allItems,
                    allCategories = allCats,
                    quickTemplateRecords = quickTpls,
                    profile = profile,
                    drafts = drafts,
                )
            }.collect { uiSnapshot ->
                _snapshot.value = uiSnapshot
            }
        }
    }

    // --- 偏好与主题 ---

    fun setCurrencyCode(code: String) {
        _currencyCode.value = code
        ioScope.launch { userPreferencesRepository.updateCurrencyCode(code) }
    }

    fun setHideAssetsByDefault(hidden: Boolean) {
        _hideAssetsByDefault.value = hidden
        ioScope.launch { userPreferencesRepository.setHideAssetsByDefault(hidden) }
    }

    fun setHideMonthlyExpenseByDefault(hidden: Boolean) {
        _hideMonthlyExpenseByDefault.value = hidden
        ioScope.launch { userPreferencesRepository.setHideMonthlyExpenseByDefault(hidden) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        _themeSettings.update { it.copy(appearanceMode = mode) }
        ioScope.launch {
            userPreferencesRepository.updateThemeConfig { it.copy(appearanceModeKey = mode.name) }
        }
    }

    fun selectPalettePreset(preset: CentlorePalettePreset) {
        ioScope.launch {
            userPreferencesRepository.updateThemeConfig {
                it.copy(presetKey = preset.name, useCustomSeed = false, useDynamicColor = false)
            }
        }
    }

    fun updateCustomHue(hue: Float) {
        val clamped = hue.coerceIn(0f, 360f)
        ioScope.launch {
            userPreferencesRepository.updateThemeConfig {
                it.copy(customHue = clamped, useCustomSeed = true, useDynamicColor = false)
            }
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        ioScope.launch {
            userPreferencesRepository.updateThemeConfig { it.copy(useDynamicColor = enabled) }
        }
    }

    fun updateNickname(name: String) {
        val trimmed = name.take(50)
        _snapshot.update { it.copy(userProfile = it.userProfile.copy(nickname = trimmed)) }
        ioScope.launch { userPreferencesRepository.updateNickname(trimmed) }
    }

    fun updateAvatarUri(uriString: String?) {
        ioScope.launch { userPreferencesRepository.updateAvatarUri(uriString) }
    }

    fun updateDefaultEventName(name: String) {
        val trimmed = name.take(16)
        _snapshot.update { it.copy(defaultEventName = trimmed) }
        ioScope.launch {
            userPreferencesRepository.updateDefaultEventName(trimmed)
            ledgerDataRepository.updateDefaultEventName(trimmed)
        }
    }

    fun completeOnboarding(defaultEventName: String? = null) {
        val trimmedEvent = defaultEventName?.trim()?.take(16).orEmpty().ifEmpty { "我的日常" }
        _snapshot.update { it.copy(defaultEventName = trimmedEvent) }
        ioScope.launch {
            userPreferencesRepository.updateDefaultEventName(trimmedEvent)
            ledgerDataRepository.upsertEvent(
                LifeEventRecord(
                    id = "ev_default",
                    name = trimmedEvent,
                    isDefault = true,
                    dateLocationSubtitle = "常驻生活事件 · 每日日常归档",
                    glyphKey = GlyphKind.DAILY_JOURNAL.name,
                    toneKey = FlowerSemanticTone.PRIMARY_CONTAINER.name,
                    budgetCents = 500_000L,
                    durationDays = 30,
                ),
            )
            userPreferencesRepository.setOnboardingCompleted(true)
        }
    }

    // --- 账户（表 1）---

    fun updateAccountBalance(accountId: String, rawInput: String) {
        val filtered = rawInput.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        onboardingInputDrafts.update { it + (accountId to filtered) }
        val cents = parseRawToCents(filtered)
        ioScope.launch { ledgerDataRepository.updateAccountBalance(accountId, cents) }
    }

    fun addAccount(
        name: String,
        initialRawBalance: String,
        subtitle: String = "自定义账户",
        glyph: GlyphKind = GlyphKind.BANK_HALL,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
        isCreditCard: Boolean = false,
    ) {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return
        val cleaned = initialRawBalance.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        val rawCents = parseRawToCents(cleaned)
        val cents = if (isCreditCard) -kotlin.math.abs(rawCents) else kotlin.math.abs(rawCents)
        val draftValue = if (isCreditCard && cents < 0L) "-${cleaned.removePrefix("-")}" else cleaned.removePrefix("-")
        val newId = "acc_${System.currentTimeMillis()}"
        val sortIdx = _snapshot.value.accounts.size
        onboardingInputDrafts.update { it + (newId to draftValue) }
        ioScope.launch {
            ledgerDataRepository.upsertAccount(
                AccountRecord(
                    id = newId,
                    name = trimmed,
                    onboardingName = trimmed,
                    subtitle = subtitle.trim().ifEmpty { "自定义账户" },
                    glyphKey = glyph.name,
                    toneKey = tone.name,
                    balanceCents = cents,
                    onboardingBalanceCents = cents,
                    isCreditCard = isCreditCard,
                    showInOnboarding = true,
                    sortOrder = sortIdx,
                ),
            )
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
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return
        val cleaned = initialRawBalance.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        val rawCents = parseRawToCents(cleaned)
        val cents = if (isCreditCard) -kotlin.math.abs(rawCents) else kotlin.math.abs(rawCents)
        val draftValue = if (isCreditCard && cents < 0L) "-${cleaned.removePrefix("-")}" else cleaned.removePrefix("-")
        val existingIdx = _snapshot.value.accounts.indexOfFirst { it.id == accountId }.coerceAtLeast(0)
        onboardingInputDrafts.update { it + (accountId to draftValue) }
        ioScope.launch {
            ledgerDataRepository.upsertAccount(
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

    fun reorderAccounts(orderedIds: List<String>) {
        if (orderedIds.size <= 1) return
        val orderMap = orderedIds.withIndex().associate { (idx, id) -> id to idx }
        _snapshot.update { cur -> cur.copy(accounts = cur.accounts.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }) }
        ioScope.launch { ledgerDataRepository.reorderAccounts(orderedIds) }
    }

    fun deleteAccount(accountId: String) {
        onboardingInputDrafts.update { it - accountId }
        ioScope.launch { ledgerDataRepository.deleteAccount(accountId) }
    }

    // --- 事件（表 2）与自定义事件图标（表 9）---

    fun addCustomEventIcon(
        label: String,
        iconKind: String,
        iconValue: String,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
    ) {
        val cleanVal = iconValue.trim()
        if (cleanVal.isEmpty()) return
        val newRec = CustomEventIconRecord(
            id = "evicon_${System.currentTimeMillis()}",
            label = label.trim().take(8).ifEmpty { cleanVal.take(4) },
            iconKind = iconKind,
            iconValue = cleanVal,
            toneKey = tone.name,
            sortOrder = _customEventIcons.value.size,
        )
        ioScope.launch { ledgerDataRepository.upsertCustomEventIcon(newRec) }
    }

    fun deleteCustomEventIcon(iconId: String) {
        ioScope.launch { ledgerDataRepository.deleteCustomEventIcon(iconId) }
    }

    fun createEvent(
        name: String,
        glyph: GlyphKind = GlyphKind.SPARKLE_STAR,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
        iconKind: String = "GLYPH",
        iconValue: String = "",
        startDateIso: String? = null,
        endDateIso: String? = null,
    ): String {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return "ev_default"
        val newId = "ev_user_${System.currentTimeMillis()}"
        val parsedStart = startDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val parsedEnd = endDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val (safeStart, safeEnd) = if (parsedStart != null && parsedEnd != null) {
            if (parsedEnd.isBefore(parsedStart)) parsedEnd to parsedStart else parsedStart to parsedEnd
        } else {
            null to null
        }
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
        ioScope.launch {
            ledgerDataRepository.upsertEvent(
                LifeEventRecord(
                    id = newId,
                    name = trimmed,
                    isDefault = false,
                    dateLocationSubtitle = subtitle,
                    glyphKey = glyph.name,
                    toneKey = tone.name,
                    budgetCents = 200_000L,
                    durationDays = durationDays,
                    startDateIso = safeStart?.toString(),
                    endDateIso = safeEnd?.toString(),
                    iconKind = iconKind,
                    iconValue = iconValue,
                ),
            )
        }
        return newId
    }

    fun updateEvent(
        eventId: String,
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        iconKind: String = "GLYPH",
        iconValue: String = "",
        startDateIso: String? = null,
        endDateIso: String? = null,
    ) {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return
        val existing = _snapshot.value.events.firstOrNull { it.id == eventId } ?: return
        val isDef = existing.isDefault
        val parsedStart = if (isDef) null else startDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val parsedEnd = if (isDef) null else endDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val (safeStart, safeEnd) = if (parsedStart != null && parsedEnd != null) {
            if (parsedEnd.isBefore(parsedStart)) parsedEnd to parsedStart else parsedStart to parsedEnd
        } else {
            null to null
        }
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
            _snapshot.update { it.copy(defaultEventName = trimmed) }
        }
        ioScope.launch {
            if (isDef) userPreferencesRepository.updateDefaultEventName(trimmed)
            ledgerDataRepository.upsertEvent(
                LifeEventRecord(
                    id = eventId,
                    name = trimmed,
                    isDefault = isDef,
                    dateLocationSubtitle = subtitle,
                    glyphKey = glyph.name,
                    toneKey = tone.name,
                    budgetCents = existing.budgetCents,
                    durationDays = durationDays,
                    startDateIso = safeStart?.toString(),
                    endDateIso = safeEnd?.toString(),
                    iconKind = iconKind,
                    iconValue = iconValue,
                ),
            )
        }
    }

    // --- 分类（表 3：大类 / 通称 / 门店）与门店商品（表 7）---

    fun addCustomCategory(
        name: String,
        kind: TransactionKind,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        parentId: String? = null,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
        statsGroupOverride: String? = null,
        nodeType: CategoryNodeType = if (parentId.isNullOrBlank()) CategoryNodeType.CATEGORY else CategoryNodeType.GENERIC,
    ): String? {
        val trimmed = name.trim().take(12)
        if (trimmed.isEmpty()) return null
        val domainKind = if (kind == TransactionKind.INCOME) DomainTransactionKind.INCOME else DomainTransactionKind.EXPENSE
        val normalizedParentId = parentId?.takeIf { it.isNotBlank() }
        val parentCat = normalizedParentId?.let { pid -> _categories.value.firstOrNull { it.id == pid } }
        val resolvedStatsGroup = statsGroupOverride?.takeIf { it.isNotBlank() }
            ?: parentCat?.statsGroup?.takeIf { it.isNotBlank() }
            ?: trimmed
        val resolvedNodeType = if (normalizedParentId == null) CategoryNodeType.CATEGORY else nodeType
        val newId = "cat_custom_${System.currentTimeMillis()}"
        val record = CategoryRecord(
            id = newId,
            name = trimmed,
            kind = domainKind,
            statsGroup = resolvedStatsGroup,
            glyphKey = glyph.name,
            toneKey = tone.name,
            isPreset = false,
            sortOrder = (_categories.value.maxOfOrNull { it.sortOrder } ?: 100) + 1,
            isArchived = false,
            parentId = normalizedParentId,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            nodeType = resolvedNodeType,
        )
        ioScope.launch { ledgerDataRepository.upsertCategory(record) }
        return newId
    }

    fun updateCustomCategory(
        categoryId: String,
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
        nodeType: CategoryNodeType? = null,
    ) {
        val existing = _categories.value.firstOrNull { it.id == categoryId } ?: return
        val trimmed = name.trim().take(12)
        if (trimmed.isEmpty()) return
        val updated = existing.copy(
            name = trimmed,
            glyphKey = glyph.name,
            toneKey = tone.name,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            nodeType = if (existing.parentId.isNullOrBlank()) {
                CategoryNodeType.CATEGORY
            } else {
                nodeType ?: existing.nodeType
            },
        )
        ioScope.launch { ledgerDataRepository.upsertCategory(updated) }
    }

    fun deleteCustomCategory(categoryId: String) {
        ioScope.launch { ledgerDataRepository.setCategoryArchived(categoryId, true) }
    }

    suspend fun addMerchantProduct(
        merchantCategoryId: String,
        name: String,
        defaultPriceCents: Long? = null,
        stickerKind: String = "EMOJI_TEXT",
        stickerValue: String = "🍽️",
    ): MerchantProductRecord? {
        val trimmed = name.trim().take(20)
        if (merchantCategoryId.isBlank() || trimmed.isEmpty()) return null
        val record = MerchantProductRecord(
            id = "prod_${UUID.randomUUID()}",
            merchantCategoryId = merchantCategoryId,
            name = trimmed,
            defaultPriceCents = defaultPriceCents?.takeIf { it > 0L },
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            usageCount = 0,
            lastUsedAtEpochMs = System.currentTimeMillis(),
            isPreset = false,
            isArchived = false,
        )
        ledgerDataRepository.upsertMerchantProduct(record)
        return record
    }

    fun deleteMerchantProduct(productId: String) {
        ioScope.launch { ledgerDataRepository.setMerchantProductArchived(productId, true) }
    }

    // --- 快捷记账模板（表 8）---

    fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ) {
        val cleanTitle = title.trim().take(12)
        if (cleanTitle.isEmpty() || amountCents <= 0L) return
        val displayCatLabel = resolveTemplateParentCategoryLabel(
            allCategories = _categories.value,
            categoryName = categoryName,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        val record = QuickTemplateRecord(
            id = "tpl_${System.currentTimeMillis()}",
            title = cleanTitle,
            subtitle = if (accountName.isNotBlank()) "$displayCatLabel · $accountName" else displayCatLabel,
            categoryName = categoryName,
            accountName = accountName,
            amountCents = amountCents,
            glyphKey = glyph.name,
            toneKey = tone.name,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            sortOrder = _quickTemplateRecords.value.size,
        )
        ioScope.launch { ledgerDataRepository.upsertQuickTemplate(record) }
    }

    fun deleteQuickTemplate(templateId: String) {
        ioScope.launch { ledgerDataRepository.deleteQuickTemplate(templateId) }
    }

    // --- 账单、点单/购物明细与附件（表 4 / 表 5 / 表 6）---

    fun observeTransactionItems(txId: String): Flow<List<TransactionItemRecord>> =
        ledgerDataRepository.observeTransactionItems(txId)

    fun observeTransactionAttachments(txId: String): Flow<List<TransactionAttachmentRecord>> =
        ledgerDataRepository.observeTransactionAttachments(txId)

    suspend fun replaceTransactionItemsSuspend(txId: String, items: List<TransactionItemRecord>) {
        val bound = items.mapIndexed { idx, item ->
            item.copy(
                id = item.id.ifBlank { "item_${UUID.randomUUID()}" },
                transactionId = txId,
                sortOrder = idx,
            )
        }
        ledgerDataRepository.replaceTransactionItems(txId, bound)
    }

    fun replaceTransactionItems(txId: String, items: List<TransactionItemRecord>) {
        ioScope.launch { replaceTransactionItemsSuspend(txId, items) }
    }

    fun deleteTransaction(txId: String) {
        ioScope.launch { ledgerDataRepository.deleteTransactionWithBalanceRollback(txId) }
    }

    // 同步等待落库的记账方法（彻底消除主账单未落库导致购物清单外键失败的竞态 Bug）
    suspend fun recordTransactionSuspend(
        kind: TransactionKind,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        eventId: String,
        note: String,
        categoryId: String = "",
        statsGroup: String = "",
        accountId: String? = null,
        toAccountId: String? = null,
        toAccountName: String? = null,
        items: List<TransactionItemRecord> = emptyList(),
        attachments: List<TransactionAttachmentRecord> = emptyList(),
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ): String {
        if (amountCents <= 0L) return ""
        val accounts = _snapshot.value.accounts
        val matchedFrom = accountId?.let { id -> accounts.firstOrNull { it.id == id } }
            ?: accounts.firstOrNull { it.profileName == accountName || it.onboardingName == accountName }
        val matchedTo = toAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        val resolvedFromId = matchedFrom?.id.orEmpty()
        val resolvedFromDisplay = matchedFrom?.let { acc ->
            if (acc.subtitle.isNotBlank()) "${acc.profileName} (${acc.subtitle})" else acc.profileName
        } ?: accountName.ifBlank { "未指定账户" }
        val resolvedAccountLabel = if (kind == TransactionKind.TRANSFER && matchedTo != null) {
            val toDisplay = if (matchedTo.subtitle.isNotBlank()) "${matchedTo.profileName} (${matchedTo.subtitle})" else matchedTo.profileName
            "$resolvedFromDisplay → $toDisplay"
        } else if (kind == TransactionKind.TRANSFER && !toAccountName.isNullOrBlank()) {
            "$resolvedFromDisplay → $toAccountName"
        } else {
            resolvedFromDisplay
        }

        val now = LocalDateTime.now()
        val timeLabel = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val dateGroupLabel = "今天 · ${now.monthValue}月${now.dayOfMonth}日"

        val resolvedCategoryName = if (kind == TransactionKind.TRANSFER) "转账" else categoryName
        val title = note.trim().ifEmpty { resolvedCategoryName }
        val allCats = _categories.value
        val matchedCategory = when {
            kind == TransactionKind.TRANSFER -> null
            categoryId.isNotBlank() -> allCats.firstOrNull { it.id == categoryId }
            else -> null
        } ?: if (kind != TransactionKind.TRANSFER && stickerKind != "GLYPH" && stickerValue.isNotBlank()) {
            allCats.firstOrNull { !it.isArchived && it.stickerValue == stickerValue }
                ?: allCats.firstOrNull { it.stickerValue == stickerValue }
        } else {
            null
        } ?: if (kind != TransactionKind.TRANSFER) {
            allCats.firstOrNull { !it.isArchived && it.name == categoryName }
                ?: allCats.firstOrNull { it.name == categoryName }
        } else {
            null
        }
        val matchedParentCategory = matchedCategory?.parentId
            ?.takeIf { it.isNotBlank() }
            ?.let { pid -> allCats.firstOrNull { it.id == pid } }

        val resolvedCategoryId = matchedCategory?.id ?: when {
            categoryId.isNotBlank() -> categoryId
            kind == TransactionKind.INCOME -> "cat_salary"
            categoryName == "餐饮" -> "cat_dining"
            categoryName in setOf("交通", "通勤") -> "cat_transit"
            categoryName == "购物" -> "cat_shopping"
            categoryName == "娱乐" -> "cat_leisure"
            categoryName in setOf("厨房物品", "厨余物品") -> "cat_kitchen"
            categoryName in setOf("生活用品", "居家") -> "cat_daily_goods"
            categoryName == "生活缴费" -> "cat_utilities"
            categoryName == "医疗" -> "cat_medical"
            categoryName == "人情" -> "cat_social"
            categoryName == "运动" -> "cat_fitness"
            categoryName == "数码" -> "cat_digital"
            else -> "cat_dining"
        }
        val resolvedStatsGroup = statsGroup.ifBlank {
            matchedCategory?.statsGroup?.takeIf { it.isNotBlank() }
                ?: matchedParentCategory?.statsGroup?.takeIf { it.isNotBlank() }
                ?: when (kind) {
                    TransactionKind.INCOME -> "工资收入"
                    TransactionKind.TRANSFER -> "账户转账"
                    TransactionKind.EXPENSE -> when (categoryName) {
                        "餐饮", "饮品", "零食" -> "餐饮美食"
                        "交通", "通勤", "旅行" -> "交通出行"
                        "厨房物品", "厨余物品" -> "厨房物品"
                        "生活用品", "居家" -> "生活用品"
                        "生活缴费" -> "生活缴费"
                        "娱乐" -> "休闲玩乐"
                        "医疗", "运动" -> "运动健康"
                        "人情" -> "人情往来"
                        else -> "日常购物"
                    }
                }
        }
        val txId = "tx_new_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val boundItems = items.mapIndexed { idx, item ->
            item.copy(
                id = item.id.ifBlank { "item_${UUID.randomUUID()}" },
                transactionId = txId,
                sortOrder = idx,
            )
        }
        val boundAttachments = attachments.mapIndexed { idx, att ->
            att.copy(transactionId = txId, sortOrder = idx)
        }
        val txRecord = TransactionRecord(
            id = txId,
            title = title,
            kind = if (kind == TransactionKind.INCOME) DomainTransactionKind.INCOME else DomainTransactionKind.EXPENSE,
            categoryId = resolvedCategoryId,
            categoryName = resolvedCategoryName,
            statsGroup = resolvedStatsGroup,
            glyphKey = glyph.name,
            toneKey = tone.name,
            accountId = resolvedFromId,
            accountName = resolvedAccountLabel,
            eventId = eventId,
            amountCents = amountCents,
            timeOrDateLabel = timeLabel,
            dateGroupLabel = dateGroupLabel,
            isToday = true,
            inCurrentMonth = true,
            note = note.trim(),
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        if (kind == TransactionKind.TRANSFER && matchedTo != null) {
            ledgerDataRepository.recordTransferWithBalanceUpdate(
                tx = txRecord,
                fromAccountId = resolvedFromId,
                toAccountId = matchedTo.id,
                attachments = boundAttachments,
            )
        } else {
            recordTransactionUseCase(
                tx = txRecord,
                items = boundItems,
                attachments = boundAttachments,
            )
        }
        return txId
    }

    fun addTransactionAsync(
        kind: TransactionKind,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
        eventId: String,
        note: String,
        categoryId: String = "",
        statsGroup: String = "",
        accountId: String? = null,
        toAccountId: String? = null,
        toAccountName: String? = null,
        items: List<TransactionItemRecord> = emptyList(),
        attachments: List<TransactionAttachmentRecord> = emptyList(),
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ) {
        ioScope.launch {
            recordTransactionSuspend(
                kind = kind,
                amountCents = amountCents,
                categoryName = categoryName,
                glyph = glyph,
                tone = tone,
                accountName = accountName,
                eventId = eventId,
                note = note,
                categoryId = categoryId,
                statsGroup = statsGroup,
                accountId = accountId,
                toAccountId = toAccountId,
                toAccountName = toAccountName,
                items = items,
                attachments = attachments,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
            )
        }
    }

    private data class RoomCoreBundle(
        val accounts: List<AccountRecord>,
        val events: List<LifeEventRecord>,
        val transactions: List<TransactionRecord>,
        val allItems: List<TransactionItemRecord>,
    )
}

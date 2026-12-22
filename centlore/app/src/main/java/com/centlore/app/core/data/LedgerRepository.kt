package com.centlore.app.core.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentlorePalettePreset
import com.centlore.app.core.designsystem.theme.CentloreThemeSettings
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.MemoryStoryItem
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.UserProfile
import com.centlore.data.di.CentloreDataContainer
import com.centlore.data.local.storage.AttachmentStorageManager
import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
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
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

// 事件独立相册照片（无消费风景/生活照，按事件独立目录本地持久化，不污染任何账单流水与统计）
data class StandaloneEventPhoto(
    val id: String,
    val eventId: String,
    val file: File,
    val isVideo: Boolean,
    val createdAtEpochMs: Long,
)

fun formatPhotoEpochDateLabel(epochMs: Long): String {
    val dt = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return if (dt.year == today.year) {
        "${dt.monthValue}月${dt.dayOfMonth}日"
    } else {
        "${dt.year}年${dt.monthValue}月${dt.dayOfMonth}日"
    }
}

data class LedgerSnapshot(
    val userProfile: UserProfile = UserProfile(),
    val defaultEventName: String = "我的日常",
    val monthlyBudgetCents: Long = 500_000L,
    val baseMonthRecordCount: Int = 0,
    val historicalRecordCount: Int = 0,
    val pendingLiabilityCents: Long = 0L,
    val accounts: List<Account> = emptyList(),
    val events: List<LifeEvent> = seedDefaultEvents(),
    val transactions: List<Transaction> = emptyList(),
    val quickTemplates: List<QuickTemplateItem> = defaultQuickTemplates(),
    val memoryStories: List<MemoryStoryItem> = emptyList(),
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

    val totalExpenseCents: Long
        get() = transactions
            .filter { it.kind == TransactionKind.EXPENSE }
            .sumOf { it.amountCents }

    val totalIncomeCents: Long
        get() = transactions
            .filter { it.kind == TransactionKind.INCOME }
            .sumOf { it.amountCents }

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
        get() = transactions.count { it.inCurrentMonth }

    val totalRecordedTxCount: Int
        get() = transactions.size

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

    private val _categories = MutableStateFlow(defaultPreviewCategories())
    val categories: StateFlow<List<CategoryRecord>> = _categories.asStateFlow()

    private val _themeSettings = MutableStateFlow(CentloreThemeSettings())
    val themeSettings: StateFlow<CentloreThemeSettings> = _themeSettings.asStateFlow()

    private val _currencyCode = MutableStateFlow("CNY")
    val currencyCode: StateFlow<String> = _currencyCode.asStateFlow()

    private val _hideAssetsByDefault = MutableStateFlow(true)
    val hideAssetsByDefault: StateFlow<Boolean> = _hideAssetsByDefault.asStateFlow()

    private val _hideMonthlyExpenseByDefault = MutableStateFlow(false)
    val hideMonthlyExpenseByDefault: StateFlow<Boolean> = _hideMonthlyExpenseByDefault.asStateFlow()

    private val _customEventIcons = MutableStateFlow<List<CustomEventIconItem>>(emptyList())
    val customEventIcons: StateFlow<List<CustomEventIconItem>> = _customEventIcons.asStateFlow()

    // null 表示启动时 DataStore 尚未完成首次读取；读取完成后变为 true/false，防止冷启动闪现欢迎页
    private val _onboardingCompleted = MutableStateFlow<Boolean?>(null)
    val onboardingCompleted: StateFlow<Boolean?> = _onboardingCompleted.asStateFlow()

    private val _startupReady = MutableStateFlow(false)
    val startupReady: StateFlow<Boolean> = _startupReady.asStateFlow()

    @Volatile
    private var dataStoreHydrated = false

    @Volatile
    private var roomSnapshotHydrated = false

    private fun refreshStartupReady() {
        if (dataStoreHydrated && roomSnapshotHydrated && !_startupReady.value) {
            _startupReady.value = true
        }
    }

    fun setCurrencyCode(code: String) {
        _currencyCode.value = code
        container?.let { c ->
            ioScope.launch { c.userPreferencesRepository.updateCurrencyCode(code) }
        }
    }

    private val _standaloneEventPhotos = MutableStateFlow<Map<String, List<StandaloneEventPhoto>>>(emptyMap())
    val standaloneEventPhotos: StateFlow<Map<String, List<StandaloneEventPhoto>>> = _standaloneEventPhotos.asStateFlow()

    // 全局热流缓存全部账单附件，页面往返返回时首帧即可同步拿到附件清单，彻底避免 collectAsState(initial = emptyList()) 闪烁
    private val _allTransactionAttachments = MutableStateFlow<List<TransactionAttachmentRecord>>(emptyList())
    val allTransactionAttachments: StateFlow<List<TransactionAttachmentRecord>> = _allTransactionAttachments.asStateFlow()

    @Volatile
    private var standalonePhotosLoaded: Boolean = false

    fun ensureStandaloneEventPhotosLoaded(context: Context) {
        if (standalonePhotosLoaded) return
        standalonePhotosLoaded = true
        val appCtx = context.applicationContext
        ioScope.launch {
            _standaloneEventPhotos.value = scanStandaloneEventPhotos(appCtx)
        }
    }

    fun addStandaloneEventPhotos(context: Context, eventId: String, uris: List<Uri>) {
        if (eventId.isBlank() || uris.isEmpty()) return
        val appCtx = context.applicationContext
        ioScope.launch {
            val eventDir = File(File(appCtx.filesDir, "event_photos"), eventId).apply { mkdirs() }
            val nowBase = System.currentTimeMillis()
            uris.forEachIndexed { idx, uri ->
                val mime = runCatching { appCtx.contentResolver.getType(uri) }.getOrNull().orEmpty()
                val ext = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(mime)
                    ?.lowercase()
                    ?.filter { it.isLetterOrDigit() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: if (mime.startsWith("video/")) "mp4" else "jpg"
                val stamp = nowBase + idx
                val dest = File(eventDir, "${stamp}_${UUID.randomUUID()}.$ext")
                runCatching {
                    appCtx.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
            _standaloneEventPhotos.value = scanStandaloneEventPhotos(appCtx)
        }
    }

    fun deleteStandaloneEventPhoto(context: Context, eventId: String, photoId: String) {
        if (eventId.isBlank() || photoId.isBlank()) return
        val appCtx = context.applicationContext
        val target = _standaloneEventPhotos.value[eventId]?.firstOrNull { it.id == photoId }
        _standaloneEventPhotos.update { current ->
            val filtered = current[eventId].orEmpty().filterNot { it.id == photoId }
            if (filtered.isEmpty()) current - eventId else current + (eventId to filtered)
        }
        ioScope.launch {
            runCatching { target?.file?.delete() }
            _standaloneEventPhotos.value = scanStandaloneEventPhotos(appCtx)
        }
    }

    fun deleteTransactionAttachment(context: Context, attachmentId: String, relativePath: String?) {
        if (attachmentId.isBlank()) return
        val appCtx = context.applicationContext
        ioScope.launch {
            container?.ledgerRepository?.deleteTransactionAttachment(attachmentId)
            if (!relativePath.isNullOrBlank()) {
                runCatching {
                    val f = File(appCtx.filesDir, relativePath)
                    if (f.exists()) f.delete()
                }
            }
        }
    }

    private fun scanStandaloneEventPhotos(context: Context): Map<String, List<StandaloneEventPhoto>> {
        val root = File(context.filesDir, "event_photos")
        if (!root.exists() || !root.isDirectory) return emptyMap()
        val result = LinkedHashMap<String, List<StandaloneEventPhoto>>()
        root.listFiles()?.filter { it.isDirectory }?.forEach { eventDir ->
            val evId = eventDir.name
            val photos = eventDir.listFiles()
                ?.filter { it.isFile && it.length() > 0L }
                ?.map { f ->
                    val prefix = f.name.substringBefore('_').toLongOrNull()
                    val ts = prefix ?: f.lastModified()
                    val ext = f.extension.lowercase()
                    val video = ext in setOf("mp4", "mkv", "mov", "webm", "3gp", "m4v")
                    StandaloneEventPhoto(
                        id = "evphoto_${evId}_${f.name}",
                        eventId = evId,
                        file = f,
                        isVideo = video,
                        createdAtEpochMs = ts,
                    )
                }
                ?.sortedByDescending { it.createdAtEpochMs }
                .orEmpty()
            if (photos.isNotEmpty()) {
                result[evId] = photos
            }
        }
        return result
    }

    fun setHideAssetsByDefault(hidden: Boolean) {
        _hideAssetsByDefault.value = hidden
        container?.let { c ->
            ioScope.launch { c.userPreferencesRepository.setHideAssetsByDefault(hidden) }
        }
    }

    fun setHideMonthlyExpenseByDefault(hidden: Boolean) {
        _hideMonthlyExpenseByDefault.value = hidden
        container?.let { c ->
            ioScope.launch { c.userPreferencesRepository.setHideMonthlyExpenseByDefault(hidden) }
        }
    }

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
        val newItem = QuickTemplateItem(
            id = "tpl_${System.currentTimeMillis()}",
            title = cleanTitle,
            subtitle = if (accountName.isNotBlank()) "$displayCatLabel · $accountName" else displayCatLabel,
            categoryName = categoryName,
            accountName = accountName,
            amountCents = amountCents,
            glyph = glyph,
            tone = tone,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        val updated = (_snapshot.value.quickTemplates + newItem).take(8)
        _snapshot.update { it.copy(quickTemplates = updated) }
        persistQuickTemplates(updated)
    }

    fun deleteQuickTemplate(templateId: String) {
        val updated = _snapshot.value.quickTemplates.filterNot { it.id == templateId }
        _snapshot.update { it.copy(quickTemplates = updated) }
        persistQuickTemplates(updated)
    }

    private fun persistQuickTemplates(list: List<QuickTemplateItem>) {
        val serialized = serializeQuickTemplates(list)
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateQuickTemplatesSerialized(serialized)
            }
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

        // 实时订阅 DataStore 主题配置与首次启动完成状态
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
                _hideAssetsByDefault.value = profile.hideAssetsByDefault
                _hideMonthlyExpenseByDefault.value = profile.hideMonthlyExpenseByDefault
                _customEventIcons.value = parseCustomEventIcons(profile.customEventIconsSerialized)
                _onboardingCompleted.value = profile.onboardingCompleted
                dataStoreHydrated = true
                refreshStartupReady()
            }
        }

        // 先完成数据库预置/迁移校验，再开始订阅 Room 快照，确保冷启动首帧即含完整真实数据、绝不闪现空态
        ioScope.launch {
            dataContainer.ledgerRepository.seedInitialDataIfEmpty()

            // 实时订阅表 3 分类列表（预置 + 自定义）
            launch {
                dataContainer.ledgerRepository.observeCategories(includeArchived = false).collect { list ->
                    if (list.isNotEmpty()) {
                        _categories.value = list
                    }
                }
            }

            // 实时订阅表 6 全部账单影像附件至全局热流，避免返回主页/相册/事件详情时附件先变空再重绘
            launch {
                dataContainer.ledgerRepository.observeAllTransactionAttachments().collect { list ->
                    _allTransactionAttachments.value = list
                }
            }

            // 实时合并 Room 账户/事件/流水/商品明细 + DataStore 用户资料（唯一数据源）
            val coreRoomFlow = combine(
                dataContainer.ledgerRepository.observeAccounts(),
                dataContainer.ledgerRepository.observeEvents(),
                dataContainer.ledgerRepository.observeTransactions(),
                dataContainer.ledgerRepository.observeAllTransactionItems(),
            ) { accounts, events, transactions, allItems ->
                RoomCoreBundle(accounts, events, transactions, allItems)
            }
            combine(
                coreRoomFlow,
                dataContainer.userPreferencesRepository.observeUserProfile(),
                _categories,
                onboardingInputDrafts,
            ) { room, profile, allCats, drafts ->
                mapToUiSnapshot(room.accounts, room.events, room.transactions, room.allItems, allCats, profile, drafts)
            }.collect { uiSnapshot ->
                _snapshot.value = uiSnapshot
                if (!roomSnapshotHydrated) {
                    roomSnapshotHydrated = true
                    refreshStartupReady()
                }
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

    fun replaceTransactionItems(txId: String, items: List<TransactionItemRecord>) {
        val bound = items.mapIndexed { idx, item ->
            item.copy(
                id = item.id.ifBlank { "item_${UUID.randomUUID()}" },
                transactionId = txId,
                sortOrder = idx,
            )
        }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.replaceTransactionItems(txId, bound)
            }
        }
    }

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

    fun addCustomEventIcon(
        label: String,
        iconKind: String,
        iconValue: String,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
    ) {
        val cleanVal = iconValue.trim()
        if (cleanVal.isEmpty()) return
        val newItem = CustomEventIconItem(
            id = "evicon_${System.currentTimeMillis()}",
            label = label.trim().take(8).ifEmpty { cleanVal.take(4) },
            iconKind = iconKind,
            iconValue = cleanVal,
            tone = tone,
        )
        val updated = (_customEventIcons.value + newItem).take(24)
        _customEventIcons.value = updated
        persistCustomEventIcons(updated)
    }

    fun deleteCustomEventIcon(iconId: String) {
        val updated = _customEventIcons.value.filterNot { it.id == iconId }
        _customEventIcons.value = updated
        persistCustomEventIcons(updated)
    }

    private fun persistCustomEventIcons(items: List<CustomEventIconItem>) {
        val serialized = serializeCustomEventIcons(items)
        container?.let { c ->
            ioScope.launch {
                c.userPreferencesRepository.updateCustomEventIconsSerialized(serialized)
            }
        }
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
            (java.time.temporal.ChronoUnit.DAYS.between(safeStart, safeEnd).toInt() + 1).coerceAtLeast(1)
        } else {
            30
        }
        val subtitle = if (safeStart != null && safeEnd != null) {
            "${safeStart.monthValue}.${safeStart.dayOfMonth} — ${safeEnd.monthValue}.${safeEnd.dayOfMonth}"
        } else {
            "长期事件"
        }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.upsertEvent(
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
            (java.time.temporal.ChronoUnit.DAYS.between(safeStart, safeEnd).toInt() + 1).coerceAtLeast(1)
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
        container?.let { c ->
            ioScope.launch {
                if (isDef) {
                    c.userPreferencesRepository.updateDefaultEventName(trimmed)
                }
                c.ledgerRepository.upsertEvent(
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
    }

    fun addCustomCategory(
        name: String,
        kind: TransactionKind,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        parentId: String? = null,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
        statsGroupOverride: String? = null,
    ): String? {
        val trimmed = name.trim().take(12)
        if (trimmed.isEmpty()) return null
        val domainKind = if (kind == TransactionKind.INCOME) {
            DomainTransactionKind.INCOME
        } else {
            DomainTransactionKind.EXPENSE
        }
        val parentCat = parentId?.let { pid -> _categories.value.firstOrNull { it.id == pid } }
        val statsGroup = statsGroupOverride?.takeIf { it.isNotBlank() }
            ?: parentCat?.statsGroup
            ?: if (domainKind == DomainTransactionKind.INCOME) "自定义收入" else "自定义支出"
        val newId = "cat_custom_${System.currentTimeMillis()}"
        val nextSort = (_categories.value.maxOfOrNull { it.sortOrder } ?: 150) + 1
        val record = CategoryRecord(
            id = newId,
            name = trimmed,
            kind = domainKind,
            statsGroup = statsGroup,
            glyphKey = glyph.name,
            toneKey = tone.name,
            isPreset = false,
            sortOrder = nextSort,
            isArchived = false,
            parentId = parentId,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        _categories.update { it + record }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.upsertCategory(record)
            }
        }
        return newId
    }

    fun updateCategory(
        categoryId: String,
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        stickerKind: String,
        stickerValue: String,
    ) {
        val trimmed = name.trim().take(12)
        if (trimmed.isEmpty()) return
        val existing = _categories.value.firstOrNull { it.id == categoryId } ?: return
        val updated = existing.copy(
            name = trimmed,
            glyphKey = glyph.name,
            toneKey = tone.name,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        _categories.update { list -> list.map { if (it.id == categoryId) updated else it } }
        container?.let { c ->
            ioScope.launch {
                c.ledgerRepository.upsertCategory(updated)
            }
        }
    }

    suspend fun persistStickerImage(
        context: Context,
        uri: Uri,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val storage = container?.attachmentStorageManager ?: AttachmentStorageManager(context.applicationContext)
            val resolver = context.applicationContext.contentResolver
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while ((bounds.outWidth / sample) > 512 && (bounds.outHeight / sample) > 512) {
                sample *= 2
            }
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching null

            // 居中裁切为正方形并缩放到 240x240，作为轻巧高清贴纸保存在私有目录
            val side = minOf(decoded.width, decoded.height)
            val left = (decoded.width - side) / 2
            val top = (decoded.height - side) / 2
            val cropped = android.graphics.Bitmap.createBitmap(decoded, left, top, side, side)
            val scaled = android.graphics.Bitmap.createScaledBitmap(cropped, 240, 240, true)
            if (cropped !== decoded) decoded.recycle()
            if (scaled !== cropped) cropped.recycle()

            val relPath = "${AttachmentStorageManager.BASE_DIR}/stickers/${UUID.randomUUID()}.jpg"
            val destFile = storage.resolveFile(relPath)
            destFile.outputStream().use { out ->
                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
            }
            scaled.recycle()
            relPath
        }.getOrNull()
    }

    fun archiveCategory(categoryId: String) {
        _categories.update { list -> list.filterNot { it.id == categoryId } }
        container?.let { c ->
            ioScope.launch {
                c.manageCategoryUseCase.archiveCategory(categoryId)
            }
        }
    }

    suspend fun persistMediaAttachments(
        context: Context,
        pickedMedia: List<Pair<Uri, Boolean>>,
    ): List<TransactionAttachmentRecord> = withContext(Dispatchers.IO) {
        if (pickedMedia.isEmpty()) return@withContext emptyList()
        val storage = container?.attachmentStorageManager ?: AttachmentStorageManager(context.applicationContext)
        val resolver = context.applicationContext.contentResolver
        val result = mutableListOf<TransactionAttachmentRecord>()
        pickedMedia.forEachIndexed { idx, (uri, isVideo) ->
            runCatching {
                val mime = resolver.getType(uri).orEmpty()
                val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                val ext = when {
                    !extFromMime.isNullOrBlank() -> extFromMime
                    isVideo -> "mp4"
                    else -> "jpg"
                }
                val relPath = storage.createRelativePath(extension = ext)
                val destFile = storage.resolveFile(relPath)
                resolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching
                if (destFile.length() > 0L) {
                    result += TransactionAttachmentRecord(
                        id = "att_${UUID.randomUUID()}",
                        transactionId = "",
                        relativePath = relPath,
                        caption = if (isVideo) "VIDEO" else "",
                        sortOrder = idx,
                    )
                }
            }
        }
        result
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
        // 统一按 categoryId → 二级贴纸标识 → 分类名精准匹配分类表，彻底修复快捷模板二级子类（如公交/地铁/瑞幸等）误落入「日常购物」的 Bug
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
        val txId = "tx_new_${System.currentTimeMillis()}"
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
            kind = if (kind == TransactionKind.INCOME) {
                DomainTransactionKind.INCOME
            } else {
                DomainTransactionKind.EXPENSE
            },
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
        container?.let { c ->
            ioScope.launch {
                if (kind == TransactionKind.TRANSFER && matchedTo != null) {
                    c.ledgerRepository.recordTransferWithBalanceUpdate(
                        tx = txRecord,
                        fromAccountId = resolvedFromId,
                        toAccountId = matchedTo.id,
                        attachments = boundAttachments,
                    )
                } else {
                    c.recordTransactionUseCase(
                        tx = txRecord,
                        items = boundItems,
                        attachments = boundAttachments,
                    )
                }
            }
        }
        return txId
    }

    private data class RoomCoreBundle(
        val accounts: List<AccountRecord>,
        val events: List<LifeEventRecord>,
        val transactions: List<TransactionRecord>,
        val allItems: List<TransactionItemRecord>,
    )

    private fun mapToUiSnapshot(
        accounts: List<AccountRecord>,
        events: List<LifeEventRecord>,
        transactions: List<TransactionRecord>,
        allItems: List<TransactionItemRecord>,
        allCategories: List<CategoryRecord>,
        profile: UserProfileData,
        drafts: Map<String, String>,
    ): LedgerSnapshot {
        val eventNameById = events.associate { it.id to it.name }
        val defaultEventIds = events.filter { it.isDefault }.map { it.id }.toSet()
        val itemsByTx = allItems.groupBy { it.transactionId }
        val categoryById = allCategories.associateBy { it.id }

        val uiTransactions = transactions.map { tx ->
            val catRec = categoryById[tx.categoryId]
            val parentCatName = catRec?.parentId
                ?.takeIf { it.isNotBlank() }
                ?.let { pid -> categoryById[pid]?.name }
                .orEmpty()
            Transaction(
                id = tx.id,
                title = tx.title,
                kind = if (tx.kind == DomainTransactionKind.INCOME) TransactionKind.INCOME else TransactionKind.EXPENSE,
                categoryName = tx.categoryName,
                parentCategoryName = parentCatName,
                statsGroup = catRec?.statsGroup?.takeIf { it.isNotBlank() } ?: tx.statsGroup,
                glyph = runCatching { GlyphKind.valueOf(tx.glyphKey) }.getOrDefault(GlyphKind.COFFEE),
                tone = runCatching { FlowerSemanticTone.valueOf(tx.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
                accountName = tx.accountName,
                eventId = tx.eventId,
                eventBadgeLabel = if (tx.eventId !in defaultEventIds) eventNameById[tx.eventId] else null,
                amountCents = tx.amountCents,
                timestampEpochMs = tx.timestampEpochMs,
                timeOrDateLabel = tx.timeOrDateLabel,
                dateGroupLabel = tx.dateGroupLabel,
                isToday = tx.isToday,
                inCurrentMonth = tx.inCurrentMonth,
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

        val today = LocalDate.now()
        val currentMonthTotalDays = YearMonth.now().lengthOfMonth()
        val uiEvents = events.map { ev ->
            val evTxs = uiTransactions.filter { it.eventId == ev.id }
            val spend = evTxs.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amountCents }
            val startD = ev.startDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val endD = ev.endDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val hasRange = startD != null && endD != null
            val rangeShort = when {
                ev.isDefault -> "本月常驻"
                hasRange -> "${startD!!.monthValue}.${startD.dayOfMonth} — ${endD!!.monthValue}.${endD.dayOfMonth}"
                else -> "长期"
            }
            val typeLbl = when {
                ev.isDefault -> "默认常驻"
                hasRange -> rangeShort
                else -> "长期事件"
            }
            val grad = if (ev.isDefault) 0xFFCBEBE6L to 0xFFE1F3EFL else 0xFF3E6F6CL to 0xFF83A096L
            val duration = when {
                ev.isDefault -> currentMonthTotalDays
                hasRange -> (java.time.temporal.ChronoUnit.DAYS.between(startD, endD).toInt() + 1).coerceAtLeast(1)
                else -> ev.durationDays.coerceAtLeast(1)
            }
            val elapsed = when {
                ev.isDefault -> today.dayOfMonth
                hasRange -> when {
                    today.isBefore(startD) -> 0
                    today.isAfter(endD) -> duration
                    else -> (java.time.temporal.ChronoUnit.DAYS.between(startD, today).toInt() + 1).coerceIn(1, duration)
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

        val resolvedQuickTemplates = parseQuickTemplates(profile.quickTemplatesSerialized).map { tpl ->
            val parentLabel = resolveTemplateParentCategoryLabel(
                allCategories = allCategories,
                categoryName = tpl.categoryName,
                stickerKind = tpl.stickerKind,
                stickerValue = tpl.stickerValue,
            )
            tpl.copy(
                subtitle = if (tpl.accountName.isNotBlank()) "$parentLabel · ${tpl.accountName}" else parentLabel,
            )
        }

        return LedgerSnapshot(
            userProfile = UserProfile(
                nickname = profile.nickname,
                avatarUri = profile.avatarUri,
                recordedDays = realRecordedDays,
            ),
            defaultEventName = profile.defaultEventName,
            monthlyBudgetCents = profile.monthlyBudgetCents,
            pendingLiabilityCents = profile.pendingLiabilityCents,
            accounts = uiAccounts,
            events = uiEvents,
            transactions = uiTransactions,
            quickTemplates = resolvedQuickTemplates,
            memoryStories = emptyList(),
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

private fun resolveTemplateParentCategoryLabel(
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

private const val QUICK_TEMPLATES_EMPTY_SENTINEL = "__EMPTY__"

private fun serializeCustomEventIcons(items: List<CustomEventIconItem>): String =
    items.joinToString("\n") { item ->
        listOf(
            item.id,
            item.label.replace("|", " ").replace("\n", " "),
            item.iconKind.replace("|", ""),
            item.iconValue.replace("|", ""),
            item.tone.name,
        ).joinToString("|")
    }

private fun parseCustomEventIcons(raw: String): List<CustomEventIconItem> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 4) return@mapNotNull null
            val id = parts[0].ifBlank { return@mapNotNull null }
            val label = parts[1].ifBlank { return@mapNotNull null }
            val kind = parts[2].ifBlank { return@mapNotNull null }
            val value = parts[3].ifBlank { return@mapNotNull null }
            val tone = parts.getOrNull(4)?.let { runCatching { FlowerSemanticTone.valueOf(it) }.getOrNull() }
                ?: FlowerSemanticTone.PRIMARY_CONTAINER
            CustomEventIconItem(id = id, label = label, iconKind = kind, iconValue = value, tone = tone)
        }
        .toList()
}

private fun serializeQuickTemplates(items: List<QuickTemplateItem>): String {
    if (items.isEmpty()) return QUICK_TEMPLATES_EMPTY_SENTINEL
    return items.joinToString("\n") { item ->
        listOf(
            item.id,
            item.title.replace("|", " ").replace("\n", " "),
            item.amountCents.toString(),
            item.categoryName.replace("|", " "),
            item.glyph.name,
            item.tone.name,
            item.accountName.replace("|", " "),
            item.stickerKind.replace("|", ""),
            item.stickerValue.replace("|", ""),
        ).joinToString("|")
    }
}

private fun parseQuickTemplates(raw: String): List<QuickTemplateItem> {
    if (raw.isBlank()) return defaultQuickTemplates()
    if (raw == QUICK_TEMPLATES_EMPTY_SENTINEL) return emptyList()
    val parsed = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 6) return@mapNotNull null
            val id = parts[0].ifBlank { return@mapNotNull null }
            val title = parts[1].ifBlank { return@mapNotNull null }
            val cents = parts[2].toLongOrNull()?.takeIf { it > 0L } ?: return@mapNotNull null
            val catName = parts[3].ifBlank { "餐饮" }
            val glyph = runCatching { GlyphKind.valueOf(parts[4]) }.getOrDefault(GlyphKind.DINING_BOWL)
            val tone = runCatching { FlowerSemanticTone.valueOf(parts[5]) }.getOrDefault(FlowerSemanticTone.DINING)
            val accName = parts.getOrNull(6).orEmpty()
            val stickerKind = parts.getOrNull(7).orEmpty().ifBlank { "GLYPH" }
            val stickerValue = parts.getOrNull(8).orEmpty()
            QuickTemplateItem(
                id = id,
                title = title,
                subtitle = if (accName.isNotBlank()) "$catName · $accName" else catName,
                categoryName = catName,
                accountName = accName,
                amountCents = cents,
                glyph = glyph,
                tone = tone,
                stickerKind = stickerKind,
                stickerValue = stickerValue,
            )
        }
        .toList()
    return parsed
}

private fun defaultQuickTemplates(): List<QuickTemplateItem> = listOf(
    QuickTemplateItem("tpl_subway", "地铁通勤", "交通 · 微信支付", "交通", "微信支付", 400L, GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT),
    QuickTemplateItem("tpl_coffee", "早咖", "饮品 · 微信支付", "饮品", "微信支付", 1_500L, GlyphKind.DRINK_CUP, FlowerSemanticTone.SALAD_WECHAT),
    QuickTemplateItem("tpl_lunch", "午饭", "餐饮 · 支付宝", "餐饮", "支付宝", 1_800L, GlyphKind.DINING_BOWL, FlowerSemanticTone.DINING),
)

private fun seedDefaultEvents(): List<LifeEvent> {
    val today = LocalDate.now()
    val monthDays = YearMonth.now().lengthOfMonth()
    return listOf(
        LifeEvent(
            id = "ev_default",
            name = "我的日常",
            isDefault = true,
            dateLocationSubtitle = "常驻生活事件 · 每日日常归档",
            glyph = GlyphKind.DAILY_JOURNAL,
            tone = FlowerSemanticTone.PRIMARY_CONTAINER,
            budgetCents = 500_000L,
            durationDays = monthDays,
            displayTxCount = 0,
            spendCents = 0L,
            elapsedDays = today.dayOfMonth,
        ),
    )
}

private fun defaultPreviewCategories(): List<CategoryRecord> = listOf(
    CategoryRecord("cat_dining", "餐饮", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "DINING", true, 0),
    CategoryRecord("cat_drink", "饮品", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 1),
    CategoryRecord("cat_snack", "零食", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 2),
    CategoryRecord("cat_transit", "交通", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "TRANSIT", true, 3),
    CategoryRecord("cat_shopping", "购物", DomainTransactionKind.EXPENSE, "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", true, 4),
    CategoryRecord("cat_apparel", "服饰", DomainTransactionKind.EXPENSE, "日常购物", "APPAREL_SHIRT", "PRIMARY_CONTAINER", true, 5),
    CategoryRecord("cat_leisure", "娱乐", DomainTransactionKind.EXPENSE, "休闲玩乐", "GAMEPAD_PLAY", "SALAD_WECHAT", true, 6),
    CategoryRecord("cat_fitness", "运动", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "FITNESS_BANK", true, 7),
    CategoryRecord("cat_kitchen", "厨房物品", DomainTransactionKind.EXPENSE, "厨房物品", "KITCHEN_POT", "SHOPPING_AMBER", true, 8),
    CategoryRecord("cat_daily_goods", "生活用品", DomainTransactionKind.EXPENSE, "生活用品", "DAILY_BOTTLE", "SALAD_WECHAT", true, 9),
    CategoryRecord("cat_utilities", "生活缴费", DomainTransactionKind.EXPENSE, "生活缴费", "UTILITIES_BOLT", "PRIMARY_CONTAINER", true, 10),
    CategoryRecord("cat_digital", "数码", DomainTransactionKind.EXPENSE, "日常购物", "MONITOR_PC", "TRANSIT", true, 11),
    CategoryRecord("cat_medical", "医疗", DomainTransactionKind.EXPENSE, "运动健康", "HEART_MEDICAL", "FITNESS_BANK", true, 12),
    CategoryRecord("cat_social", "人情", DomainTransactionKind.EXPENSE, "人情往来", "GIFT_SOCIAL", "DINING", true, 13),
    CategoryRecord("cat_salary", "工资", DomainTransactionKind.INCOME, "工资收入", "DOLLAR_INCOME", "PRIMARY_CONTAINER", true, 20),
    CategoryRecord("cat_bonus", "奖金", DomainTransactionKind.INCOME, "工资收入", "TROPHY_BONUS", "SHOPPING_AMBER", true, 21),
    CategoryRecord("cat_invest", "理财", DomainTransactionKind.INCOME, "理财收益", "TREND_INVEST", "TRANSIT", true, 22),
    CategoryRecord("cat_side", "兼职", DomainTransactionKind.INCOME, "兼职副业", "BRIEFCASE_WORK", "SALAD_WECHAT", true, 23),
    CategoryRecord("cat_reimburse", "报销", DomainTransactionKind.INCOME, "报销退款", "RECEIPT_CHECK", "DINING", true, 24),
    CategoryRecord("cat_redpacket", "红包", DomainTransactionKind.INCOME, "人情往来", "REDPACKET_ENVELOPE", "FITNESS_BANK", true, 25),
    CategoryRecord("cat_sub_breakfast", "早餐", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 100, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_breakfast"),
    CategoryRecord("cat_sub_bento", "盖饭/便当", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "DINING", true, 101, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bento"),
    CategoryRecord("cat_sub_canteen", "食堂", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "TRANSIT", true, 102, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_canteen"),
    CategoryRecord("cat_sub_noodle", "粉面", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "DINING", true, 103, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_noodle"),
    CategoryRecord("cat_sub_hotpot", "火锅", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 104, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_hotpot"),
    CategoryRecord("cat_sub_bbq", "烧烤", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "DINING", true, 105, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bbq"),
    CategoryRecord("cat_sub_malatang", "麻辣烫", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 106, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_malatang"),
    CategoryRecord("cat_sub_stirfry", "炒菜/下馆子", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 107, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_stirfry"),
    CategoryRecord("cat_sub_salad", "轻食沙拉", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "SALAD_WECHAT", true, 108, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_salad"),
    CategoryRecord("cat_sub_sushi", "日料/寿司", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "DINING", true, 109, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_sushi"),
    CategoryRecord("cat_sub_dumpling", "饺子/馄饨", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "PRIMARY_CONTAINER", true, 110, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_dumpling"),
    CategoryRecord("cat_sub_flatbread", "饼", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 111, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_flatbread"),
    CategoryRecord("cat_sub_pizza", "披萨", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 112, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pizza"),
    CategoryRecord("cat_sub_mcd", "麦当劳", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 120, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mcd"),
    CategoryRecord("cat_sub_kfc", "肯德基", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 121, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_kfc"),
    CategoryRecord("cat_sub_burgerking", "汉堡王", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 122, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_burgerking"),
    CategoryRecord("cat_sub_wallace", "华莱士", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 123, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_wallace"),
    CategoryRecord("cat_sub_tastien", "塔斯汀", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "DINING", true, 124, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_tastien"),
    CategoryRecord("cat_sub_haidilao", "海底捞", DomainTransactionKind.EXPENSE, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 125, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_haidilao"),
    CategoryRecord("cat_sub_coffee", "咖啡", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "DINING", true, 200, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_coffee_generic"),
    CategoryRecord("cat_sub_milk_tea", "奶茶", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "SHOPPING_AMBER", true, 201, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bubble_tea"),
    CategoryRecord("cat_sub_sparkling", "气泡水", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 202, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_sparkling_water"),
    CategoryRecord("cat_sub_electrolyte", "电解质水", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 203, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_electrolyte"),
    CategoryRecord("cat_sub_cola", "可口可乐", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 210, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cola"),
    CategoryRecord("cat_sub_pepsi", "百事可乐", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 211, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pepsi"),
    CategoryRecord("cat_sub_ksf_tea", "康师傅冰红茶", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "DINING", true, 212, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_ksf_iced_tea"),
    CategoryRecord("cat_sub_luckin", "瑞幸咖啡", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 213, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_luckin"),
    CategoryRecord("cat_sub_starbucks", "星巴克", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 214, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_starbucks"),
    CategoryRecord("cat_sub_cotti", "库迪咖啡", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 215, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cotti"),
    CategoryRecord("cat_sub_heytea", "喜茶", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 216, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_heytea"),
    CategoryRecord("cat_sub_alittle", "一点点", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 217, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_alittle"),
    CategoryRecord("cat_sub_mixue", "蜜雪冰城", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 218, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mixue"),
    CategoryRecord("cat_sub_guming", "古茗", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 219, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_guming"),
    CategoryRecord("cat_sub_chabaidao", "茶百道", DomainTransactionKind.EXPENSE, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 220, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_chabaidao"),
    CategoryRecord("cat_sub_fruit", "鲜果切盘", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "SALAD_WECHAT", true, 300, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_fruit_bowl"),
    CategoryRecord("cat_sub_bakery", "烘焙甜点", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 301, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bakery"),
    CategoryRecord("cat_sub_chips", "薯片膨化", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 302, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_chips"),
    CategoryRecord("cat_sub_nuts", "坚果炒货", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "DINING", true, 303, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_nuts"),
    CategoryRecord("cat_sub_candy", "糖果巧克力", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "PRIMARY_CONTAINER", true, 304, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_candy"),
    CategoryRecord("cat_sub_spicy_snack", "辣条卤味", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "FITNESS_BANK", true, 305, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_spicy_snack"),
    CategoryRecord("cat_sub_icecream", "冰淇淋", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "TRANSIT", true, 306, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_icecream"),
    CategoryRecord("cat_sub_cookie", "饼干糕点", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 307, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cookie"),
    CategoryRecord("cat_sub_haoxianglai", "好想来", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "FITNESS_BANK", true, 315, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_haoxianglai"),
    CategoryRecord("cat_sub_zhaoyiming", "赵一鸣零食", DomainTransactionKind.EXPENSE, "餐饮美食", "FRUIT_SNACK", "FITNESS_BANK", true, 316, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_zhaoyiming"),
    CategoryRecord("cat_sub_subway", "地铁", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "TRANSIT", true, 400, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_subway"),
    CategoryRecord("cat_sub_bus", "公交", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 401, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bus"),
    CategoryRecord("cat_sub_taxi", "打车", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "SHOPPING_AMBER", true, 402, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_taxi"),
    CategoryRecord("cat_sub_bike", "单车", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 403, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bike"),
    CategoryRecord("cat_sub_hsr", "高铁", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "PRIMARY_CONTAINER", true, 404, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_hsr"),
    CategoryRecord("cat_sub_train", "火车", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 405, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_train"),
    CategoryRecord("cat_sub_flight", "飞机", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "TRANSIT", true, 406, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_flight"),
    CategoryRecord("cat_sub_ship", "船舶", DomainTransactionKind.EXPENSE, "交通出行", "TRANSIT", "TRANSIT", true, 407, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_ship"),
    CategoryRecord("cat_sub_mart", "超市日用", DomainTransactionKind.EXPENSE, "日常购物", "SHOPPING_BAG", "SALAD_WECHAT", true, 500, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mart"),
    CategoryRecord("cat_sub_parcel", "网购快递", DomainTransactionKind.EXPENSE, "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", true, 501, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_parcel"),
    CategoryRecord("cat_sub_jd", "京东", DomainTransactionKind.EXPENSE, "日常购物", "SHOPPING_BAG", "FITNESS_BANK", true, 510, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_jd"),
    CategoryRecord("cat_sub_taobao", "淘宝", DomainTransactionKind.EXPENSE, "日常购物", "SHOPPING_BAG", "DINING", true, 511, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_taobao"),
    CategoryRecord("cat_sub_pdd", "拼多多", DomainTransactionKind.EXPENSE, "日常购物", "SHOPPING_BAG", "FITNESS_BANK", true, 512, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pdd"),
    CategoryRecord("cat_sub_football", "足球", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "SALAD_WECHAT", true, 600, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_football"),
    CategoryRecord("cat_sub_basketball", "篮球", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "DINING", true, 601, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_basketball"),
    CategoryRecord("cat_sub_badminton", "羽毛球", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "PRIMARY_CONTAINER", true, 602, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_badminton"),
    CategoryRecord("cat_sub_pingpong", "乒乓球", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "FITNESS_BANK", true, 603, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pingpong"),
    CategoryRecord("cat_sub_swimming", "游泳", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "TRANSIT", true, 604, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_swimming"),
    CategoryRecord("cat_sub_running", "跑步", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "SHOPPING_AMBER", true, 605, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_running"),
    CategoryRecord("cat_sub_gym", "健身房", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "PRIMARY_CONTAINER", true, 606, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_gym"),
    CategoryRecord("cat_sub_cycling", "骑行", DomainTransactionKind.EXPENSE, "运动健康", "FITNESS_DUMBBELL", "SHOPPING_AMBER", true, 607, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cycling"),
    CategoryRecord("cat_sub_movie", "电影", DomainTransactionKind.EXPENSE, "休闲玩乐", "GAMEPAD_PLAY", "PRIMARY_CONTAINER", true, 700, parentId = "cat_leisure", stickerKind = "BRAND_STICKER", stickerValue = "sticker_movie"),
    CategoryRecord("cat_sub_game", "游戏", DomainTransactionKind.EXPENSE, "休闲玩乐", "GAMEPAD_PLAY", "TRANSIT", true, 701, parentId = "cat_leisure", stickerKind = "BRAND_STICKER", stickerValue = "sticker_game"),
    CategoryRecord("cat_sub_pantry_staples", "柴米油盐", DomainTransactionKind.EXPENSE, "厨房物品", "KITCHEN_POT", "SHOPPING_AMBER", true, 800, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pantry_staples"),
    CategoryRecord("cat_sub_fresh_produce", "生鲜蔬果", DomainTransactionKind.EXPENSE, "厨房物品", "KITCHEN_POT", "SALAD_WECHAT", true, 801, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_fresh_produce"),
    CategoryRecord("cat_sub_meat_egg", "肉蛋奶", DomainTransactionKind.EXPENSE, "厨房物品", "KITCHEN_POT", "DINING", true, 802, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_meat_egg"),
    CategoryRecord("cat_sub_seasoning", "调味干货", DomainTransactionKind.EXPENSE, "厨房物品", "KITCHEN_POT", "FITNESS_BANK", true, 803, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_seasoning"),
    CategoryRecord("cat_sub_cookware", "厨具餐具", DomainTransactionKind.EXPENSE, "厨房物品", "KITCHEN_POT", "PRIMARY_CONTAINER", true, 804, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cookware"),
    CategoryRecord("cat_sub_skincare", "护肤用品", DomainTransactionKind.EXPENSE, "生活用品", "DAILY_BOTTLE", "PRIMARY_CONTAINER", true, 900, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_skincare"),
    CategoryRecord("cat_sub_toiletries", "洗护清洁", DomainTransactionKind.EXPENSE, "生活用品", "DAILY_BOTTLE", "TRANSIT", true, 901, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_toiletries"),
    CategoryRecord("cat_sub_tissue_clean", "纸巾家清", DomainTransactionKind.EXPENSE, "生活用品", "DAILY_BOTTLE", "SALAD_WECHAT", true, 902, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_tissue_clean"),
    CategoryRecord("cat_sub_cosmetics", "个护美妆", DomainTransactionKind.EXPENSE, "生活用品", "DAILY_BOTTLE", "FITNESS_BANK", true, 903, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cosmetics"),
    CategoryRecord("cat_sub_storage", "收纳日杂", DomainTransactionKind.EXPENSE, "生活用品", "DAILY_BOTTLE", "SHOPPING_AMBER", true, 904, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_storage"),
    CategoryRecord("cat_sub_rent", "房租", DomainTransactionKind.EXPENSE, "生活缴费", "UTILITIES_BOLT", "DINING", true, 1000, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_rent"),
    CategoryRecord("cat_sub_water_elec_gas", "水电燃气", DomainTransactionKind.EXPENSE, "生活缴费", "UTILITIES_BOLT", "SHOPPING_AMBER", true, 1001, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_water_elec_gas"),
    CategoryRecord("cat_sub_property_fee", "物业停车", DomainTransactionKind.EXPENSE, "生活缴费", "UTILITIES_BOLT", "PRIMARY_CONTAINER", true, 1002, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_property_fee"),
    CategoryRecord("cat_sub_telecom", "话费宽带", DomainTransactionKind.EXPENSE, "生活缴费", "UTILITIES_BOLT", "TRANSIT", true, 1003, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_telecom"),
    CategoryRecord("cat_sub_subscription", "会员订阅", DomainTransactionKind.EXPENSE, "生活缴费", "UTILITIES_BOLT", "SALAD_WECHAT", true, 1004, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_subscription"),
)

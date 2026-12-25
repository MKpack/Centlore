package com.centlore.app.core.model

import androidx.annotation.StringRes
import com.centlore.app.R
import com.centlore.domain.model.TransactionItemRecord

enum class TransactionKind(@StringRes val labelRes: Int) {
    EXPENSE(R.string.tx_kind_expense),
    INCOME(R.string.tx_kind_income),
    TRANSFER(R.string.tx_kind_transfer),
}

enum class FlowerSemanticTone {
    DINING,
    TRANSIT,
    SALAD_WECHAT,
    SHOPPING_AMBER,
    FITNESS_BANK,
    PRIMARY_CONTAINER,
    NEUTRAL,
    WHITE_TRANSLUCENT,
}

enum class GlyphKind {
    DINING_BOWL,
    DRINK_CUP,
    FRUIT_SNACK,
    APPAREL_SHIRT,
    GAMEPAD_PLAY,
    TROPHY_BONUS,
    TREND_INVEST,
    BRIEFCASE_WORK,
    RECEIPT_CHECK,
    REDPACKET_ENVELOPE,
    COFFEE,
    TRANSIT,
    SALAD_BASKET,
    SHOPPING_BAG,
    DOLLAR_INCOME,
    FITNESS_DUMBBELL,
    PLANE,
    MONITOR_PC,
    HOUSE_HOME,
    KITCHEN_POT,
    DAILY_BOTTLE,
    UTILITIES_BOLT,
    CLOCK_LEISURE,
    PLAY_CIRCLE,
    HEART_MEDICAL,
    GIFT_SOCIAL,
    MORE_DOTS,
    WECHAT_BUBBLE,
    ALIPAY_CARD,
    DEBIT_CARD,
    CREDIT_CARD,
    WALLET_OTHER,
    BANK_HALL,
    BANK_CMB,
    BANK_ICBC,
    BANK_CCB,
    BANK_ABC,
    BANK_BOC,
    BANK_BOCOM,
    BANK_PSBC,
    BANK_PINGAN,
    BANK_JSB,
    BANK_JSRCB,
    CASH_WALLET,
    DAILY_JOURNAL,
    SPARKLE_STAR,
    EVENT_TRIP,
    EVENT_PET,
    EVENT_STUDY,
    EVENT_CAMERA,
    ;

    val isOfficialBrandLogo: Boolean
        get() = this == WECHAT_BUBBLE ||
            this == ALIPAY_CARD ||
            this == BANK_CMB ||
            this == BANK_ICBC ||
            this == BANK_CCB ||
            this == BANK_ABC ||
            this == BANK_BOC ||
            this == BANK_BOCOM ||
            this == BANK_PSBC ||
            this == BANK_PINGAN ||
            this == BANK_JSB ||
            this == BANK_JSRCB
}

data class UserProfile(
    val nickname: String = "",
    val avatarUri: String? = null,
    val recordedDays: Int = 1,
)

data class Account(
    val id: String,
    val onboardingName: String,
    val profileName: String = onboardingName,
    val subtitle: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val onboardingRawInput: String,
    val profileBaseDeltaCents: Long = 0L,
    val isCreditCard: Boolean = false,
    val showInOnboarding: Boolean = true,
    val trackBalance: Boolean = true,
) {
    val onboardingBalanceCents: Long
        get() {
            if (!trackBalance) return 0L
            val cleaned = onboardingRawInput.trim().replace(",", "")
            if (cleaned.isEmpty() || cleaned == "." || cleaned == "-" || cleaned == "-.") return 0L
            return runCatching {
                java.math.BigDecimal(cleaned).movePointRight(2).toLong()
            }.getOrDefault(0L)
        }

    val currentBalanceCents: Long
        get() = if (trackBalance) onboardingBalanceCents + profileBaseDeltaCents else 0L
}

data class CustomEventIconItem(
    val id: String,
    val label: String,
    val iconKind: String, // "EMOJI_TEXT" or "LOCAL_IMAGE"
    val iconValue: String,
    val tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
)

data class BuiltInEventIconPreset(
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val label: String,
)

val BuiltInEventIconPresets: List<BuiltInEventIconPreset> = listOf(
    BuiltInEventIconPreset(GlyphKind.DAILY_JOURNAL, FlowerSemanticTone.PRIMARY_CONTAINER, "日常"),
    BuiltInEventIconPreset(GlyphKind.SPARKLE_STAR, FlowerSemanticTone.PRIMARY_CONTAINER, "纪念"),
    BuiltInEventIconPreset(GlyphKind.EVENT_TRIP, FlowerSemanticTone.TRANSIT, "旅行"),
    BuiltInEventIconPreset(GlyphKind.HOUSE_HOME, FlowerSemanticTone.SHOPPING_AMBER, "置家"),
    BuiltInEventIconPreset(GlyphKind.FITNESS_DUMBBELL, FlowerSemanticTone.FITNESS_BANK, "运动"),
    BuiltInEventIconPreset(GlyphKind.EVENT_STUDY, FlowerSemanticTone.TRANSIT, "学习"),
    BuiltInEventIconPreset(GlyphKind.EVENT_PET, FlowerSemanticTone.DINING, "萌宠"),
    BuiltInEventIconPreset(GlyphKind.EVENT_CAMERA, FlowerSemanticTone.SALAD_WECHAT, "摄影"),
    BuiltInEventIconPreset(GlyphKind.DINING_BOWL, FlowerSemanticTone.DINING, "美食"),
    BuiltInEventIconPreset(GlyphKind.MONITOR_PC, FlowerSemanticTone.TRANSIT, "数码"),
    BuiltInEventIconPreset(GlyphKind.GAMEPAD_PLAY, FlowerSemanticTone.SALAD_WECHAT, "玩乐"),
    BuiltInEventIconPreset(GlyphKind.GIFT_SOCIAL, FlowerSemanticTone.FITNESS_BANK, "礼遇"),
)

enum class EventScheduleStatus {
    UPCOMING,
    ONGOING,
    ENDED,
}

data class LifeEvent(
    val id: String,
    val name: String,
    val isDefault: Boolean,
    val dateLocationSubtitle: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val budgetCents: Long,
    val durationDays: Int,
    val displayTxCount: Int,
    val spendCents: Long,
    val eventTransactions: List<Transaction> = emptyList(),
    val eventTypeLabel: String = if (isDefault) "默认常驻" else "长期事件",
    val dateRangeShort: String = "长期",
    val photoCount: Int = 0,
    val coverGradientHex: Pair<Long, Long> = 0xFF1F5356L to 0xFF7B9D91L,
    val elapsedDays: Int = durationDays,
    val startDateIso: String? = null,
    val endDateIso: String? = null,
    val iconKind: String = "GLYPH",
    val iconValue: String = "",
) {
    val startLocalDate: java.time.LocalDate?
        get() = startDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }

    val endLocalDate: java.time.LocalDate?
        get() = endDateIso?.takeIf { it.isNotBlank() }?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }

    val hasDateRange: Boolean
        get() = startLocalDate != null && endLocalDate != null

    val scheduleStatus: EventScheduleStatus
        get() {
            if (isDefault) return EventScheduleStatus.ONGOING
            val s = startLocalDate
            val e = endLocalDate
            if (s == null || e == null) return EventScheduleStatus.ONGOING
            val today = java.time.LocalDate.now()
            return when {
                today.isBefore(s) -> EventScheduleStatus.UPCOMING
                today.isAfter(e) -> EventScheduleStatus.ENDED
                else -> EventScheduleStatus.ONGOING
            }
        }

    fun containsDate(date: java.time.LocalDate): Boolean {
        val s = startLocalDate ?: return false
        val e = endLocalDate ?: return false
        return !date.isBefore(s) && !date.isAfter(e)
    }

    val dateProgress: Float
        get() = if (durationDays > 0) {
            (elapsedDays.toFloat() / durationDays.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class Transaction(
    val id: String,
    val title: String,
    val kind: TransactionKind,
    val categoryName: String,
    val parentCategoryName: String = "",
    val statsGroup: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val accountName: String = "微信支付",
    val eventId: String = "ev_default",
    val eventBadgeLabel: String? = null,
    val amountCents: Long,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val timeOrDateLabel: String,
    val dateGroupLabel: String = "",
    val isToday: Boolean = false,
    val inCurrentMonth: Boolean = true,
    val note: String = "",
    val categoryId: String = "",
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val items: List<TransactionItemRecord> = emptyList(),
)

data class QuickTemplateItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryName: String,
    val accountName: String,
    val amountCents: Long,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
)

data class MemoryStoryItem(
    val id: String,
    val dateBig: String,
    val dateLocationMeta: String,
    val monthTickLabel: String,
    val title: String,
    val storyQuote: String,
    val eventId: String,
    val eventName: String,
    val amountCents: Long,
    val mediaBadge: String,
    val hasMedia: Boolean = true,
    val gradientColors: List<Long>,
)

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
    val eventTypeLabel: String = if (isDefault) "默认常驻" else "阶段性事件",
    val dateRangeShort: String = "10.18 — 10.24",
    val photoCount: Int = 0,
    val coverGradientHex: Pair<Long, Long> = 0xFF1F5356L to 0xFF7B9D91L,
    val elapsedDays: Int = durationDays,
) {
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

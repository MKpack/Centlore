package com.centlore.app.navigation

import android.net.Uri

object CentloreDestinations {
    const val WELCOME = "onboarding/welcome"
    const val ONBOARDING_FLOW = "onboarding/flow"

    // 底部四栏主导航（首页 | 账目 | 统计 | 回忆）
    const val HOME = "main/home"
    const val HOME_EVENT_VIEW = "main/home-event"         // 05c_首页_事件视角（深链验证用）
    const val HOME_QUICK_MENU = "main/home-quick"         // 05d_记账入口_长按模板（深链验证用）
    const val LEDGER = "main/ledger"
    const val STATISTICS = "main/stats"
    const val MEMORIES = "main/memories"                  // 08a_回忆（按事件叠卡）
    const val MEMORIES_TIMELINE = "main/memories-timeline" // 08b_回忆_时间线（深链验证用）
    const val RECORD_ROUTE = "modal/add-tx?eventId={eventId}"

    const val EVENT_DETAIL = "event/detail/{eventId}?tab={tab}"
    const val TRANSACTION_DETAIL = "transaction/detail/{txId}"
    const val SHOPPING_LIST = "transaction/shopping-list/{txId}"
    const val STATISTICS_CATEGORY_DETAIL =
        "statistics/category-detail/{kind}/{period}/{dimension}/{year}/{month}/{sliceName}"
    const val STATISTICS_SUBITEM_BILLS =
        "statistics/subitem-bills/{kind}/{period}/{dimension}/{year}/{month}/{sliceName}/{subItemName}"
    const val PROFILE_ACCOUNTS = "profile/accounts"
    const val PROFILE_SETTINGS = "profile/settings"
    const val SECURITY_LOCK_SETTINGS = "profile/security"
    const val SECURITY_PIN_SETUP = "profile/security/pin-setup/{mode}"
    const val BACKUP_RESTORE = "profile/backup"
    const val BACKUP_EXPORT = "profile/backup/export"
    const val BACKUP_IMPORT = "profile/backup/import?fromWelcome={fromWelcome}"
    const val THEME_SETTINGS = "profile/theme"
    const val CATEGORY_MANAGEMENT = "profile/categories"

    const val EDIT_PROFILE_STANDALONE = "profile/edit-user"
    const val EDIT_ACCOUNTS_STANDALONE = "profile/edit-accounts"

    val MAIN_TABS = setOf(HOME, LEDGER, STATISTICS, MEMORIES)

    fun addTransaction(eventId: String? = null): String =
        if (eventId != null) "modal/add-tx?eventId=$eventId" else "modal/add-tx"

    fun eventDetail(eventId: String, initialTab: Int = 1): String = "event/detail/$eventId?tab=$initialTab"

    fun transactionDetail(txId: String): String = "transaction/detail/$txId"

    fun shoppingList(txId: String): String = "transaction/shopping-list/$txId"

    fun statisticsCategoryDetail(
        kind: String,
        period: String,
        dimension: String,
        year: Int,
        month: Int,
        sliceName: String,
    ): String =
        "statistics/category-detail/$kind/$period/$dimension/$year/$month/${Uri.encode(sliceName)}"

    fun statisticsSubItemBills(
        kind: String,
        period: String,
        dimension: String,
        year: Int,
        month: Int,
        sliceName: String,
        subItemName: String,
    ): String =
        "statistics/subitem-bills/$kind/$period/$dimension/$year/$month/${Uri.encode(sliceName)}/${Uri.encode(subItemName)}"

    fun securityPinSetup(mode: String): String = "profile/security/pin-setup/$mode"

    fun backupImport(fromWelcome: Boolean = false): String = "profile/backup/import?fromWelcome=$fromWelcome"
}

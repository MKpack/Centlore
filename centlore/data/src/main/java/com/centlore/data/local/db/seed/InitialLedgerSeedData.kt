package com.centlore.data.local.db.seed

import com.centlore.data.local.db.entity.AccountEntity
import com.centlore.data.local.db.entity.CategoryEntity
import com.centlore.data.local.db.entity.LifeEventEntity
import com.centlore.data.local.db.entity.TransactionEntity
import com.centlore.data.local.db.entity.TransactionItemEntity
import com.centlore.domain.model.DomainTransactionKind

internal object InitialLedgerSeedData {
    // 表 1：初始账户（首次启动完全为空，由用户按需自行添加）
    fun accounts(now: Long = System.currentTimeMillis()): List<AccountEntity> = emptyList()

    // 表 2：仅保留用户默认常驻事件（零演示假事件）
    fun events(now: Long = System.currentTimeMillis()): List<LifeEventEntity> = listOf(
        LifeEventEntity("ev_default", "我的日常", true, "常驻生活事件 · 每日日常归档", "DAILY_JOURNAL", "PRIMARY_CONTAINER", 500_000L, 30, now),
    )

    // 历史版本写入的演示假事件与演示假账单 ID，用于老库自动清理（绝不影响用户真实创建的账单与事件）
    val DEMO_EVENT_IDS: List<String> = listOf("ev_grad_trip", "ev_fitness", "ev_pc", "ev_nanjing")
    val DEMO_TRANSACTION_IDS: List<String> = listOf(
        "tx_1", "tx_2", "tx_3", "tx_4", "tx_5", "tx_6", "tx_7", "tx_8", "tx_9", "tx_10",
        "ev_trip_1", "ev_trip_2", "ev_trip_3", "ev_trip_4",
        "ev_fit_2", "ev_pc_1", "ev_pc_2",
        "ev_nj_1", "ev_nj_2", "ev_nj_3", "ev_nj_4",
    )

    // 表 3：预置分类表（聚焦真实高频日常生活：吃、喝、零嘴、出行、购物、服饰、玩乐、运动、居家、数码、医疗、人情；旅行归入独立生活事件）
    fun categories(now: Long = System.currentTimeMillis()): List<CategoryEntity> = listOf(
        // 支出一级大类（12 项明确日常生活场景）
        CategoryEntity("cat_dining", "餐饮", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 0, false, now),
        CategoryEntity("cat_drink", "饮品", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 1, false, now + 1),
        CategoryEntity("cat_snack", "零食", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 2, false, now + 2),
        CategoryEntity("cat_transit", "交通", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "TRANSIT", true, 3, false, now + 3),
        CategoryEntity("cat_shopping", "购物", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", true, 4, false, now + 4),
        CategoryEntity("cat_apparel", "服饰", DomainTransactionKind.EXPENSE.name, "日常购物", "APPAREL_SHIRT", "PRIMARY_CONTAINER", true, 5, false, now + 5),
        CategoryEntity("cat_leisure", "娱乐", DomainTransactionKind.EXPENSE.name, "休闲玩乐", "GAMEPAD_PLAY", "SALAD_WECHAT", true, 6, false, now + 6),
        CategoryEntity("cat_fitness", "运动", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "FITNESS_BANK", true, 7, false, now + 7),
        CategoryEntity("cat_home", "居家", DomainTransactionKind.EXPENSE.name, "居住生活", "HOUSE_HOME", "PRIMARY_CONTAINER", true, 8, false, now + 8),
        CategoryEntity("cat_digital", "数码", DomainTransactionKind.EXPENSE.name, "日常购物", "MONITOR_PC", "TRANSIT", true, 9, false, now + 9),
        CategoryEntity("cat_medical", "医疗", DomainTransactionKind.EXPENSE.name, "运动健康", "HEART_MEDICAL", "FITNESS_BANK", true, 10, false, now + 10),
        CategoryEntity("cat_social", "人情", DomainTransactionKind.EXPENSE.name, "人情往来", "GIFT_SOCIAL", "DINING", true, 11, false, now + 11),
        // 收入一级大类（6 项专属独立图标）
        CategoryEntity("cat_salary", "工资", DomainTransactionKind.INCOME.name, "工资收入", "DOLLAR_INCOME", "PRIMARY_CONTAINER", true, 20, false, now + 20),
        CategoryEntity("cat_bonus", "奖金", DomainTransactionKind.INCOME.name, "工资收入", "TROPHY_BONUS", "SHOPPING_AMBER", true, 21, false, now + 21),
        CategoryEntity("cat_invest", "理财", DomainTransactionKind.INCOME.name, "理财收益", "TREND_INVEST", "TRANSIT", true, 22, false, now + 22),
        CategoryEntity("cat_side", "兼职", DomainTransactionKind.INCOME.name, "兼职副业", "BRIEFCASE_WORK", "SALAD_WECHAT", true, 23, false, now + 23),
        CategoryEntity("cat_reimburse", "报销", DomainTransactionKind.INCOME.name, "报销退款", "RECEIPT_CHECK", "DINING", true, 24, false, now + 24),
        CategoryEntity("cat_redpacket", "红包", DomainTransactionKind.INCOME.name, "人情往来", "REDPACKET_ENVELOPE", "FITNESS_BANK", true, 25, false, now + 25),
        // 二级细项 / 高辨识度品牌与单品贴纸（饮品）
        CategoryEntity("cat_sub_ksf_tea", "康师傅冰红茶", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "DINING", true, 100, false, now + 100, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_ksf_iced_tea"),
        CategoryEntity("cat_sub_luckin", "瑞幸咖啡", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 101, false, now + 101, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_luckin"),
        CategoryEntity("cat_sub_milk_tea", "奶茶", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "SHOPPING_AMBER", true, 102, false, now + 102, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bubble_tea"),
        CategoryEntity("cat_sub_heytea", "喜茶", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 103, false, now + 103, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_heytea"),
        CategoryEntity("cat_sub_starbucks", "星巴克", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 104, false, now + 104, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_starbucks"),
        CategoryEntity("cat_sub_cola", "可乐汽水", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 105, false, now + 105, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cola"),
        // 二级细项（餐饮：10 高频品类 + 3 国民连锁 + 2 精选备选）
        CategoryEntity("cat_sub_breakfast", "早餐", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 108, false, now + 108, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_breakfast"),
        CategoryEntity("cat_sub_bento", "盖饭/便当", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 109, false, now + 109, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bento"),
        CategoryEntity("cat_sub_canteen", "食堂", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "TRANSIT", true, 110, false, now + 110, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_canteen"),
        CategoryEntity("cat_sub_noodle", "粉面", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 111, false, now + 111, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_noodle"),
        CategoryEntity("cat_sub_hotpot", "火锅", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 112, false, now + 112, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_hotpot"),
        CategoryEntity("cat_sub_bbq", "烧烤", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 113, false, now + 113, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bbq"),
        CategoryEntity("cat_sub_malatang", "麻辣烫", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 114, false, now + 114, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_malatang"),
        CategoryEntity("cat_sub_stirfry", "炒菜/下馆子", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 115, false, now + 115, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_stirfry"),
        CategoryEntity("cat_sub_salad", "轻食沙拉", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SALAD_WECHAT", true, 116, false, now + 116, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_salad"),
        CategoryEntity("cat_sub_sushi", "日料/寿司", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 117, false, now + 117, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_sushi"),
        CategoryEntity("cat_sub_mcd", "麦当劳", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 118, false, now + 118, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mcd"),
        CategoryEntity("cat_sub_kfc", "肯德基", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 119, false, now + 119, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_kfc"),
        CategoryEntity("cat_sub_haidilao", "海底捞", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 120, false, now + 120, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_haidilao"),
        CategoryEntity("cat_sub_dumpling", "饺子/馄饨", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "PRIMARY_CONTAINER", true, 121, false, now + 121, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_dumpling"),
        CategoryEntity("cat_sub_pizza", "披萨", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 122, false, now + 122, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pizza"),
        // 二级细项（零食）
        CategoryEntity("cat_sub_fruit", "鲜果切盘", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SALAD_WECHAT", true, 126, false, now + 126, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_fruit_bowl"),
        CategoryEntity("cat_sub_bakery", "烘焙甜点", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 127, false, now + 127, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bakery"),
        // 二级细项（交通）
        CategoryEntity("cat_sub_subway", "地铁", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "TRANSIT", true, 130, false, now + 130, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_subway"),
        CategoryEntity("cat_sub_taxi", "打车", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "SHOPPING_AMBER", true, 131, false, now + 131, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_taxi"),
        CategoryEntity("cat_sub_bike", "单车", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 132, false, now + 132, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bike"),
        // 二级细项（购物 / 娱乐 / 居家）
        CategoryEntity("cat_sub_mart", "超市日用", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "SALAD_WECHAT", true, 140, false, now + 140, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mart"),
        CategoryEntity("cat_sub_parcel", "网购快递", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", true, 141, false, now + 141, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_parcel"),
        CategoryEntity("cat_sub_movie", "电影", DomainTransactionKind.EXPENSE.name, "休闲玩乐", "GAMEPAD_PLAY", "PRIMARY_CONTAINER", true, 150, false, now + 150, parentId = "cat_leisure", stickerKind = "BRAND_STICKER", stickerValue = "sticker_movie"),
        CategoryEntity("cat_sub_game", "游戏", DomainTransactionKind.EXPENSE.name, "休闲玩乐", "GAMEPAD_PLAY", "TRANSIT", true, 151, false, now + 151, parentId = "cat_leisure", stickerKind = "BRAND_STICKER", stickerValue = "sticker_game"),
    )

    // 表 4：正式启用零假流水
    fun transactions(base: Long = System.currentTimeMillis()): List<TransactionEntity> = emptyList()

    // 表 5：正式启用零假明细
    fun transactionItems(): List<TransactionItemEntity> = emptyList()
}

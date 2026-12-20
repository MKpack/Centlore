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
        CategoryEntity("cat_kitchen", "厨房物品", DomainTransactionKind.EXPENSE.name, "厨房物品", "KITCHEN_POT", "SHOPPING_AMBER", true, 8, false, now + 8),
        CategoryEntity("cat_daily_goods", "生活用品", DomainTransactionKind.EXPENSE.name, "生活用品", "DAILY_BOTTLE", "SALAD_WECHAT", true, 9, false, now + 9),
        CategoryEntity("cat_utilities", "生活缴费", DomainTransactionKind.EXPENSE.name, "生活缴费", "UTILITIES_BOLT", "PRIMARY_CONTAINER", true, 10, false, now + 10),
        CategoryEntity("cat_digital", "数码", DomainTransactionKind.EXPENSE.name, "日常购物", "MONITOR_PC", "TRANSIT", true, 11, false, now + 11),
        CategoryEntity("cat_medical", "医疗", DomainTransactionKind.EXPENSE.name, "运动健康", "HEART_MEDICAL", "FITNESS_BANK", true, 12, false, now + 12),
        CategoryEntity("cat_social", "人情", DomainTransactionKind.EXPENSE.name, "人情往来", "GIFT_SOCIAL", "DINING", true, 13, false, now + 13),
        // 收入一级大类（6 项专属独立图标）
        CategoryEntity("cat_salary", "工资", DomainTransactionKind.INCOME.name, "工资收入", "DOLLAR_INCOME", "PRIMARY_CONTAINER", true, 20, false, now + 20),
        CategoryEntity("cat_bonus", "奖金", DomainTransactionKind.INCOME.name, "工资收入", "TROPHY_BONUS", "SHOPPING_AMBER", true, 21, false, now + 21),
        CategoryEntity("cat_invest", "理财", DomainTransactionKind.INCOME.name, "理财收益", "TREND_INVEST", "TRANSIT", true, 22, false, now + 22),
        CategoryEntity("cat_side", "兼职", DomainTransactionKind.INCOME.name, "兼职副业", "BRIEFCASE_WORK", "SALAD_WECHAT", true, 23, false, now + 23),
        CategoryEntity("cat_reimburse", "报销", DomainTransactionKind.INCOME.name, "报销退款", "RECEIPT_CHECK", "DINING", true, 24, false, now + 24),
        CategoryEntity("cat_redpacket", "红包", DomainTransactionKind.INCOME.name, "人情往来", "REDPACKET_ENVELOPE", "FITNESS_BANK", true, 25, false, now + 25),
        // 二级细项（餐饮：具体饮食内容 12 项在前，品牌店名 6 项在后）
        CategoryEntity("cat_sub_breakfast", "早餐", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 100, false, now + 100, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_breakfast"),
        CategoryEntity("cat_sub_bento", "盖饭/便当", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 101, false, now + 101, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bento"),
        CategoryEntity("cat_sub_canteen", "食堂", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "TRANSIT", true, 102, false, now + 102, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_canteen"),
        CategoryEntity("cat_sub_noodle", "粉面", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 103, false, now + 103, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_noodle"),
        CategoryEntity("cat_sub_hotpot", "火锅", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 104, false, now + 104, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_hotpot"),
        CategoryEntity("cat_sub_bbq", "烧烤", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 105, false, now + 105, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bbq"),
        CategoryEntity("cat_sub_malatang", "麻辣烫", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 106, false, now + 106, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_malatang"),
        CategoryEntity("cat_sub_stirfry", "炒菜/下馆子", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 107, false, now + 107, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_stirfry"),
        CategoryEntity("cat_sub_salad", "轻食沙拉", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SALAD_WECHAT", true, 108, false, now + 108, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_salad"),
        CategoryEntity("cat_sub_sushi", "日料/寿司", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 109, false, now + 109, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_sushi"),
        CategoryEntity("cat_sub_dumpling", "饺子/馄饨", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "PRIMARY_CONTAINER", true, 110, false, now + 110, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_dumpling"),
        CategoryEntity("cat_sub_flatbread", "饼", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 111, false, now + 111, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_flatbread"),
        CategoryEntity("cat_sub_pizza", "披萨", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 112, false, now + 112, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pizza"),
        // 餐饮品牌（置后）
        CategoryEntity("cat_sub_mcd", "麦当劳", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 120, false, now + 120, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mcd"),
        CategoryEntity("cat_sub_kfc", "肯德基", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 121, false, now + 121, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_kfc"),
        CategoryEntity("cat_sub_burgerking", "汉堡王", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "SHOPPING_AMBER", true, 122, false, now + 122, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_burgerking"),
        CategoryEntity("cat_sub_wallace", "华莱士", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 123, false, now + 123, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_wallace"),
        CategoryEntity("cat_sub_tastien", "塔斯汀", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "DINING", true, 124, false, now + 124, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_tastien"),
        CategoryEntity("cat_sub_haidilao", "海底捞", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DINING_BOWL", "FITNESS_BANK", true, 125, false, now + 125, parentId = "cat_dining", stickerKind = "BRAND_STICKER", stickerValue = "sticker_haidilao"),

        // 二级细项（饮品：具体饮品内容在前，品牌名在后）
        CategoryEntity("cat_sub_coffee", "咖啡", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "DINING", true, 200, false, now + 200, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_coffee_generic"),
        CategoryEntity("cat_sub_milk_tea", "奶茶", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "SHOPPING_AMBER", true, 201, false, now + 201, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bubble_tea"),
        CategoryEntity("cat_sub_sparkling", "气泡水", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 202, false, now + 202, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_sparkling_water"),
        CategoryEntity("cat_sub_electrolyte", "电解质水", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 203, false, now + 203, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_electrolyte"),
        // 饮品品牌（置后）
        CategoryEntity("cat_sub_cola", "可口可乐", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 210, false, now + 210, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cola"),
        CategoryEntity("cat_sub_pepsi", "百事可乐", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 211, false, now + 211, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pepsi"),
        CategoryEntity("cat_sub_ksf_tea", "康师傅冰红茶", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "DINING", true, 212, false, now + 212, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_ksf_iced_tea"),
        CategoryEntity("cat_sub_luckin", "瑞幸咖啡", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 213, false, now + 213, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_luckin"),
        CategoryEntity("cat_sub_starbucks", "星巴克", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 214, false, now + 214, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_starbucks"),
        CategoryEntity("cat_sub_cotti", "库迪咖啡", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 215, false, now + 215, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cotti"),
        CategoryEntity("cat_sub_heytea", "喜茶", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 216, false, now + 216, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_heytea"),
        CategoryEntity("cat_sub_alittle", "一点点", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "SALAD_WECHAT", true, 217, false, now + 217, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_alittle"),
        CategoryEntity("cat_sub_mixue", "蜜雪冰城", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "FITNESS_BANK", true, 218, false, now + 218, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mixue"),
        CategoryEntity("cat_sub_guming", "古茗", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "PRIMARY_CONTAINER", true, 219, false, now + 219, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_guming"),
        CategoryEntity("cat_sub_chabaidao", "茶百道", DomainTransactionKind.EXPENSE.name, "餐饮美食", "DRINK_CUP", "TRANSIT", true, 220, false, now + 220, parentId = "cat_drink", stickerKind = "BRAND_STICKER", stickerValue = "sticker_chabaidao"),

        // 二级细项（零食：种类在前，零食超市在后）
        CategoryEntity("cat_sub_fruit", "鲜果切盘", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SALAD_WECHAT", true, 300, false, now + 300, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_fruit_bowl"),
        CategoryEntity("cat_sub_bakery", "烘焙甜点", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 301, false, now + 301, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bakery"),
        CategoryEntity("cat_sub_chips", "薯片膨化", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 302, false, now + 302, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_chips"),
        CategoryEntity("cat_sub_nuts", "坚果炒货", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "DINING", true, 303, false, now + 303, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_nuts"),
        CategoryEntity("cat_sub_candy", "糖果巧克力", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "PRIMARY_CONTAINER", true, 304, false, now + 304, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_candy"),
        CategoryEntity("cat_sub_spicy_snack", "辣条卤味", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "FITNESS_BANK", true, 305, false, now + 305, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_spicy_snack"),
        CategoryEntity("cat_sub_icecream", "冰淇淋", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "TRANSIT", true, 306, false, now + 306, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_icecream"),
        CategoryEntity("cat_sub_cookie", "饼干糕点", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "SHOPPING_AMBER", true, 307, false, now + 307, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cookie"),
        // 零食超市（置后）
        CategoryEntity("cat_sub_haoxianglai", "好想来", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "FITNESS_BANK", true, 315, false, now + 315, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_haoxianglai"),
        CategoryEntity("cat_sub_zhaoyiming", "赵一鸣零食", DomainTransactionKind.EXPENSE.name, "餐饮美食", "FRUIT_SNACK", "FITNESS_BANK", true, 316, false, now + 316, parentId = "cat_snack", stickerKind = "BRAND_STICKER", stickerValue = "sticker_zhaoyiming"),

        // 二级细项（交通：8 种出行方式）
        CategoryEntity("cat_sub_subway", "地铁", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "TRANSIT", true, 400, false, now + 400, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_subway"),
        CategoryEntity("cat_sub_bus", "公交", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 401, false, now + 401, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bus"),
        CategoryEntity("cat_sub_taxi", "打车", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "SHOPPING_AMBER", true, 402, false, now + 402, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_taxi"),
        CategoryEntity("cat_sub_bike", "单车", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 403, false, now + 403, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_bike"),
        CategoryEntity("cat_sub_hsr", "高铁", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "PRIMARY_CONTAINER", true, 404, false, now + 404, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_hsr"),
        CategoryEntity("cat_sub_train", "火车", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "SALAD_WECHAT", true, 405, false, now + 405, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_train"),
        CategoryEntity("cat_sub_flight", "飞机", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "TRANSIT", true, 406, false, now + 406, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_flight"),
        CategoryEntity("cat_sub_ship", "船舶", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "TRANSIT", true, 407, false, now + 407, parentId = "cat_transit", stickerKind = "BRAND_STICKER", stickerValue = "sticker_ship"),

        // 二级细项（购物：品类在前，平台品牌在后）
        CategoryEntity("cat_sub_mart", "超市日用", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "SALAD_WECHAT", true, 500, false, now + 500, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_mart"),
        CategoryEntity("cat_sub_parcel", "网购快递", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", true, 501, false, now + 501, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_parcel"),
        CategoryEntity("cat_sub_jd", "京东", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "FITNESS_BANK", true, 510, false, now + 510, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_jd"),
        CategoryEntity("cat_sub_taobao", "淘宝", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "DINING", true, 511, false, now + 511, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_taobao"),
        CategoryEntity("cat_sub_pdd", "拼多多", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "FITNESS_BANK", true, 512, false, now + 512, parentId = "cat_shopping", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pdd"),

        // 二级细项（运动：常见体育项目）
        CategoryEntity("cat_sub_football", "足球", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "SALAD_WECHAT", true, 600, false, now + 600, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_football"),
        CategoryEntity("cat_sub_basketball", "篮球", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "DINING", true, 601, false, now + 601, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_basketball"),
        CategoryEntity("cat_sub_badminton", "羽毛球", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "PRIMARY_CONTAINER", true, 602, false, now + 602, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_badminton"),
        CategoryEntity("cat_sub_pingpong", "乒乓球", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "FITNESS_BANK", true, 603, false, now + 603, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pingpong"),
        CategoryEntity("cat_sub_swimming", "游泳", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "TRANSIT", true, 604, false, now + 604, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_swimming"),
        CategoryEntity("cat_sub_running", "跑步", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "SHOPPING_AMBER", true, 605, false, now + 605, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_running"),
        CategoryEntity("cat_sub_gym", "健身房", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "PRIMARY_CONTAINER", true, 606, false, now + 606, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_gym"),
        CategoryEntity("cat_sub_cycling", "骑行", DomainTransactionKind.EXPENSE.name, "运动健康", "FITNESS_DUMBBELL", "SHOPPING_AMBER", true, 607, false, now + 607, parentId = "cat_fitness", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cycling"),

        // 二级细项（娱乐）
        CategoryEntity("cat_sub_movie", "电影", DomainTransactionKind.EXPENSE.name, "休闲玩乐", "GAMEPAD_PLAY", "PRIMARY_CONTAINER", true, 700, false, now + 700, parentId = "cat_leisure", stickerKind = "BRAND_STICKER", stickerValue = "sticker_movie"),
        CategoryEntity("cat_sub_game", "游戏", DomainTransactionKind.EXPENSE.name, "休闲玩乐", "GAMEPAD_PLAY", "TRANSIT", true, 701, false, now + 701, parentId = "cat_leisure", stickerKind = "BRAND_STICKER", stickerValue = "sticker_game"),

        // 二级细项（厨房物品：柴米油盐、生鲜蔬果、肉蛋奶、调味干货、厨具餐具）
        CategoryEntity("cat_sub_pantry_staples", "柴米油盐", DomainTransactionKind.EXPENSE.name, "厨房物品", "KITCHEN_POT", "SHOPPING_AMBER", true, 800, false, now + 800, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_pantry_staples"),
        CategoryEntity("cat_sub_fresh_produce", "生鲜蔬果", DomainTransactionKind.EXPENSE.name, "厨房物品", "KITCHEN_POT", "SALAD_WECHAT", true, 801, false, now + 801, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_fresh_produce"),
        CategoryEntity("cat_sub_meat_egg", "肉蛋奶", DomainTransactionKind.EXPENSE.name, "厨房物品", "KITCHEN_POT", "DINING", true, 802, false, now + 802, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_meat_egg"),
        CategoryEntity("cat_sub_seasoning", "调味干货", DomainTransactionKind.EXPENSE.name, "厨房物品", "KITCHEN_POT", "FITNESS_BANK", true, 803, false, now + 803, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_seasoning"),
        CategoryEntity("cat_sub_cookware", "厨具餐具", DomainTransactionKind.EXPENSE.name, "厨房物品", "KITCHEN_POT", "PRIMARY_CONTAINER", true, 804, false, now + 804, parentId = "cat_kitchen", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cookware"),

        // 二级细项（生活用品：护肤用品、洗护清洁、纸巾家清、个护美妆、收纳日杂）
        CategoryEntity("cat_sub_skincare", "护肤用品", DomainTransactionKind.EXPENSE.name, "生活用品", "DAILY_BOTTLE", "PRIMARY_CONTAINER", true, 900, false, now + 900, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_skincare"),
        CategoryEntity("cat_sub_toiletries", "洗护清洁", DomainTransactionKind.EXPENSE.name, "生活用品", "DAILY_BOTTLE", "TRANSIT", true, 901, false, now + 901, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_toiletries"),
        CategoryEntity("cat_sub_tissue_clean", "纸巾家清", DomainTransactionKind.EXPENSE.name, "生活用品", "DAILY_BOTTLE", "SALAD_WECHAT", true, 902, false, now + 902, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_tissue_clean"),
        CategoryEntity("cat_sub_cosmetics", "个护美妆", DomainTransactionKind.EXPENSE.name, "生活用品", "DAILY_BOTTLE", "FITNESS_BANK", true, 903, false, now + 903, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_cosmetics"),
        CategoryEntity("cat_sub_storage", "收纳日杂", DomainTransactionKind.EXPENSE.name, "生活用品", "DAILY_BOTTLE", "SHOPPING_AMBER", true, 904, false, now + 904, parentId = "cat_daily_goods", stickerKind = "BRAND_STICKER", stickerValue = "sticker_storage"),

        // 二级细项（生活缴费：房租、水电燃气、物业停车、话费宽带、会员订阅）
        CategoryEntity("cat_sub_rent", "房租", DomainTransactionKind.EXPENSE.name, "生活缴费", "UTILITIES_BOLT", "DINING", true, 1000, false, now + 1000, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_rent"),
        CategoryEntity("cat_sub_water_elec_gas", "水电燃气", DomainTransactionKind.EXPENSE.name, "生活缴费", "UTILITIES_BOLT", "SHOPPING_AMBER", true, 1001, false, now + 1001, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_water_elec_gas"),
        CategoryEntity("cat_sub_property_fee", "物业停车", DomainTransactionKind.EXPENSE.name, "生活缴费", "UTILITIES_BOLT", "PRIMARY_CONTAINER", true, 1002, false, now + 1002, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_property_fee"),
        CategoryEntity("cat_sub_telecom", "话费宽带", DomainTransactionKind.EXPENSE.name, "生活缴费", "UTILITIES_BOLT", "TRANSIT", true, 1003, false, now + 1003, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_telecom"),
        CategoryEntity("cat_sub_subscription", "会员订阅", DomainTransactionKind.EXPENSE.name, "生活缴费", "UTILITIES_BOLT", "SALAD_WECHAT", true, 1004, false, now + 1004, parentId = "cat_utilities", stickerKind = "BRAND_STICKER", stickerValue = "sticker_subscription"),
    )

    // 表 4：正式启用零假流水
    fun transactions(base: Long = System.currentTimeMillis()): List<TransactionEntity> = emptyList()

    // 表 5：正式启用零假明细
    fun transactionItems(): List<TransactionItemEntity> = emptyList()
}

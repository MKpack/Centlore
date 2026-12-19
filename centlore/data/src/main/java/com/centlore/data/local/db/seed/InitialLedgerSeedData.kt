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

    // 表 2：初始专属事件
    fun events(now: Long = System.currentTimeMillis()): List<LifeEventEntity> = listOf(
        LifeEventEntity("ev_default", "我的日常", true, "常驻生活事件 · 每日日常归档", "DAILY_JOURNAL", "PRIMARY_CONTAINER", 500_000L, 30, now),
        LifeEventEntity("ev_grad_trip", "毕业旅行", false, "10月18日 — 10月24日 · 大理 & 丽江", "PLANE", "TRANSIT", 320_000L, 7, now + 1),
        LifeEventEntity("ev_fitness", "健身计划", false, "9月01日 — 进行中 · 力量与体能训练", "FITNESS_DUMBBELL", "FITNESS_BANK", 150_000L, 30, now + 2),
        LifeEventEntity("ev_pc", "组装电脑", false, "10月02日 — 10月15日 · ITX 桌面主机", "MONITOR_PC", "SHOPPING_AMBER", 700_000L, 14, now + 3),
        LifeEventEntity("ev_nanjing", "南京周末游", false, "11月15日 — 11月17日 · 玄武湖 & 秦淮河", "TRANSIT", "TRANSIT", 200_000L, 3, now + 4),
    )

    // 表 3：预置分类表（涵盖 12 个高频支出分类 + 6 个高频收入分类，支持用户后续持续新增自定义分类）
    fun categories(now: Long = System.currentTimeMillis()): List<CategoryEntity> = listOf(
        // 支出分类
        CategoryEntity("cat_dining", "餐饮", DomainTransactionKind.EXPENSE.name, "餐饮美食", "COFFEE", "DINING", true, 0, false, now),
        CategoryEntity("cat_drink", "饮品", DomainTransactionKind.EXPENSE.name, "餐饮美食", "SALAD_BASKET", "SALAD_WECHAT", true, 1, false, now + 1),
        CategoryEntity("cat_transit", "通勤", DomainTransactionKind.EXPENSE.name, "交通出行", "TRANSIT", "TRANSIT", true, 2, false, now + 2),
        CategoryEntity("cat_shopping", "购物", DomainTransactionKind.EXPENSE.name, "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", true, 3, false, now + 3),
        CategoryEntity("cat_leisure", "娱乐", DomainTransactionKind.EXPENSE.name, "日常购物", "PLAY_CIRCLE", "SALAD_WECHAT", true, 4, false, now + 4),
        CategoryEntity("cat_home", "居家", DomainTransactionKind.EXPENSE.name, "居住生活", "HOUSE_HOME", "PRIMARY_CONTAINER", true, 5, false, now + 5),
        CategoryEntity("cat_medical", "医疗", DomainTransactionKind.EXPENSE.name, "居住生活", "HEART_MEDICAL", "FITNESS_BANK", true, 6, false, now + 6),
        CategoryEntity("cat_social", "人情", DomainTransactionKind.EXPENSE.name, "日常购物", "GIFT_SOCIAL", "NEUTRAL", true, 7, false, now + 7),
        CategoryEntity("cat_fitness", "运动", DomainTransactionKind.EXPENSE.name, "居住生活", "FITNESS_DUMBBELL", "FITNESS_BANK", true, 8, false, now + 8),
        CategoryEntity("cat_digital", "数码", DomainTransactionKind.EXPENSE.name, "日常购物", "MONITOR_PC", "SHOPPING_AMBER", true, 9, false, now + 9),
        CategoryEntity("cat_travel", "旅行", DomainTransactionKind.EXPENSE.name, "交通出行", "PLANE", "TRANSIT", true, 10, false, now + 10),
        CategoryEntity("cat_hobby", "休闲", DomainTransactionKind.EXPENSE.name, "日常购物", "CLOCK_LEISURE", "DINING", true, 11, false, now + 11),
        // 收入分类
        CategoryEntity("cat_salary", "工资", DomainTransactionKind.INCOME.name, "工资收入", "DOLLAR_INCOME", "PRIMARY_CONTAINER", true, 20, false, now + 20),
        CategoryEntity("cat_bonus", "奖金", DomainTransactionKind.INCOME.name, "工资收入", "SPARKLE_STAR", "SHOPPING_AMBER", true, 21, false, now + 21),
        CategoryEntity("cat_invest", "理财", DomainTransactionKind.INCOME.name, "理财收益", "BANK_HALL", "TRANSIT", true, 22, false, now + 22),
        CategoryEntity("cat_side", "兼职", DomainTransactionKind.INCOME.name, "兼职副业", "MONITOR_PC", "SALAD_WECHAT", true, 23, false, now + 23),
        CategoryEntity("cat_reimburse", "报销", DomainTransactionKind.INCOME.name, "报销退款", "CASH_WALLET", "DINING", true, 24, false, now + 24),
        CategoryEntity("cat_redpacket", "红包", DomainTransactionKind.INCOME.name, "人情往来", "GIFT_SOCIAL", "FITNESS_BANK", true, 25, false, now + 25),
    )

    // 表 4：主账单大表初始流水（accountId 置空以避免外键绑定未创建的初始账户）
    fun transactions(base: Long = System.currentTimeMillis()): List<TransactionEntity> = listOf(
        TransactionEntity("tx_1", "瑞幸冰美式", DomainTransactionKind.EXPENSE.name, "cat_dining", "餐饮", "餐饮美食", "COFFEE", "DINING", null, "微信支付", null, "ev_default", 1_650L, base - 1_000L, "09:18", "今天 · 11月18日", true, true, ""),
        TransactionEntity("tx_2", "地铁通勤", DomainTransactionKind.EXPENSE.name, "cat_transit", "交通", "交通出行", "TRANSIT", "TRANSIT", null, "支付宝", null, "ev_default", 400L, base - 2_000L, "08:42", "今天 · 11月18日", true, true, ""),
        TransactionEntity("tx_3", "轻食鸡肉沙拉", DomainTransactionKind.EXPENSE.name, "cat_dining", "餐饮", "餐饮美食", "SALAD_BASKET", "SALAD_WECHAT", null, "微信支付", null, "ev_default", 2_400L, base - 3_000L, "12:15", "今天 · 11月18日", true, true, ""),
        TransactionEntity("tx_4", "月度薪资", DomainTransactionKind.INCOME.name, "cat_salary", "工资", "工资收入", "DOLLAR_INCOME", "PRIMARY_CONTAINER", null, "招商银行储蓄卡", null, "ev_default", 500_000L, base - 86_400_000L, "10:00", "昨天 · 11月17日", false, true, ""),
        TransactionEntity("tx_5", "健身房月卡续费", DomainTransactionKind.EXPENSE.name, "cat_fitness", "运动", "居住生活", "FITNESS_DUMBBELL", "FITNESS_BANK", null, "招商银行储蓄卡", null, "ev_fitness", 19_900L, base - 86_500_000L, "18:30", "昨天 · 11月17日", false, true, ""),
        TransactionEntity("tx_6", "盒马日用品采买", DomainTransactionKind.EXPENSE.name, "cat_shopping", "购物", "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", null, "微信支付", null, "ev_default", 12_900L, base - 86_600_000L, "19:40", "昨天 · 11月17日", false, true, ""),
        TransactionEntity("tx_7", "周末聚餐与日常三餐", DomainTransactionKind.EXPENSE.name, "cat_dining", "餐饮", "餐饮美食", "COFFEE", "DINING", null, "微信支付", null, "ev_default", 139_950L, base - 5 * 86_400_000L, "19:10", "11月12日", false, true, ""),
        TransactionEntity("tx_8", "秋冬衣物与日用添置", DomainTransactionKind.EXPENSE.name, "cat_shopping", "购物", "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", null, "支付宝", null, "ev_default", 69_380L, base - 7 * 86_400_000L, "15:25", "11月10日", false, true, ""),
        TransactionEntity("tx_9", "城际高铁与打车出行", DomainTransactionKind.EXPENSE.name, "cat_transit", "交通", "交通出行", "TRANSIT", "TRANSIT", null, "支付宝", null, "ev_default", 61_320L, base - 11 * 86_400_000L, "09:05", "11月06日", false, true, ""),
        TransactionEntity("tx_10", "水电燃气与宽带物业", DomainTransactionKind.EXPENSE.name, "cat_home", "居家", "居住生活", "HOUSE_HOME", "PRIMARY_CONTAINER", null, "招商银行储蓄卡", null, "ev_default", 34_950L, base - 14 * 86_400_000L, "11:20", "11月03日", false, true, ""),
        // 毕业旅行事件流水
        TransactionEntity("ev_trip_1", "往返机票（含税）", DomainTransactionKind.EXPENSE.name, "cat_transit", "交通", "交通出行", "PLANE", "TRANSIT", null, "支付宝", null, "ev_grad_trip", 124_000L, base - 30 * 86_400_000L, "10月18日", "10月18日", false, false, ""),
        TransactionEntity("ev_trip_2", "洱海边民宿 3 晚", DomainTransactionKind.EXPENSE.name, "cat_home", "住宿", "居住生活", "HOUSE_HOME", "PRIMARY_CONTAINER", null, "微信支付", null, "ev_grad_trip", 86_000L, base - 29 * 86_400_000L, "10月19日", "10月19日", false, false, ""),
        TransactionEntity("ev_trip_3", "野生菌火锅聚餐", DomainTransactionKind.EXPENSE.name, "cat_dining", "餐饮", "餐饮美食", "COFFEE", "DINING", null, "微信支付", null, "ev_grad_trip", 31_800L, base - 28 * 86_400_000L, "10月20日", "10月20日", false, false, ""),
        TransactionEntity("ev_trip_4", "环海单车与玉龙雪山门票", DomainTransactionKind.EXPENSE.name, "cat_leisure", "玩乐", "日常购物", "CLOCK_LEISURE", "SALAD_WECHAT", null, "微信支付", null, "ev_grad_trip", 26_200L, base - 26 * 86_400_000L, "10月22日", "10月22日", false, false, ""),
        // 健身计划流水
        TransactionEntity("ev_fit_2", "乳清蛋白粉与训练护腕", DomainTransactionKind.EXPENSE.name, "cat_fitness", "运动", "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", null, "微信支付", null, "ev_fitness", 69_100L, base - 20 * 86_400_000L, "10月29日", "10月29日", false, false, ""),
        // 组装电脑流水
        TransactionEntity("ev_pc_1", "显卡与主板套装", DomainTransactionKind.EXPENSE.name, "cat_digital", "数码", "日常购物", "MONITOR_PC", "SHOPPING_AMBER", null, "招商银行储蓄卡", null, "ev_pc", 468_000L, base - 42 * 86_400_000L, "10月05日", "10月05日", false, false, ""),
        TransactionEntity("ev_pc_2", "机箱电源与固态硬盘", DomainTransactionKind.EXPENSE.name, "cat_digital", "数码", "日常购物", "SHOPPING_BAG", "SHOPPING_AMBER", null, "招商银行储蓄卡", null, "ev_pc", 174_000L, base - 35 * 86_400_000L, "10月12日", "10月12日", false, false, ""),
        // 南京周末游流水（合计 ¥ 1,480.00）
        TransactionEntity("ev_nj_1", "老门东盐水鸭与小吃", DomainTransactionKind.EXPENSE.name, "cat_dining", "餐饮", "餐饮美食", "COFFEE", "DINING", null, "微信支付", null, "ev_nanjing", 16_800L, base - 2 * 86_400_000L, "11月16日", "11月16日", false, false, ""),
        TransactionEntity("ev_nj_2", "夫子庙精品民宿 2 晚", DomainTransactionKind.EXPENSE.name, "cat_home", "住宿", "居住生活", "HOUSE_HOME", "PRIMARY_CONTAINER", null, "支付宝", null, "ev_nanjing", 78_000L, base - 3 * 86_400_000L, "11月15日", "11月15日", false, false, ""),
        TransactionEntity("ev_nj_3", "往返高铁二等座", DomainTransactionKind.EXPENSE.name, "cat_transit", "交通", "交通出行", "TRANSIT", "TRANSIT", null, "支付宝", null, "ev_nanjing", 32_600L, base - 21 * 86_400_000L, "10月28日预付", "10月28日", false, false, ""),
        TransactionEntity("ev_nj_4", "秦淮河画舫与咖啡", DomainTransactionKind.EXPENSE.name, "cat_leisure", "玩乐", "日常购物", "PLAY_CIRCLE", "SALAD_WECHAT", null, "微信支付", null, "ev_nanjing", 20_600L, base - 2 * 86_400_000L - 3600_000L, "11月16日", "11月16日", false, false, ""),
    )

    // 表 5：点单/购物明细示例
    fun transactionItems(): List<TransactionItemEntity> = listOf(
        TransactionItemEntity("item_trip3_1", "ev_trip_3", "土鸡野生菌锅底", 1, 16_800L, 16_800L, "", 0),
        TransactionItemEntity("item_trip3_2", "ev_trip_3", "见手青拼盘", 1, 9_800L, 9_800L, "", 1),
        TransactionItemEntity("item_trip3_3", "ev_trip_3", "云南米线与饮品", 2, 2_600L, 5_200L, "", 2),
        TransactionItemEntity("item_tx6_1", "tx_6", "鲜牛奶 950ml", 2, 1_950L, 3_900L, "", 0),
        TransactionItemEntity("item_tx6_2", "tx_6", "抽纸整箱", 1, 4_500L, 4_500L, "", 1),
        TransactionItemEntity("item_tx6_3", "tx_6", "洗护补充装", 1, 4_500L, 4_500L, "", 2),
    )
}

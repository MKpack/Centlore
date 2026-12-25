package com.centlore.app.core.locale

import com.centlore.app.core.model.GlyphKind
import com.centlore.domain.model.ProtectedDestination
import java.util.Locale

/**
 * 预置分类图标、二级贴纸、门店菜单、统计分组、系统日期标签及受保护页面名称的实时多语言映射器：
 * - 英文模式下自动将所有系统预置名称翻译为地道简洁英文，用户自定义改名的条目保持原样不被覆盖
 * - 中文模式下直接返回原中文名称
 */
object PresetTextLocalizer {

    fun isEnglish(): Boolean = Locale.getDefault().language.equals("en", ignoreCase = true)

    fun categoryName(categoryId: String?, rawName: String): String {
        if (!isEnglish() || rawName.isBlank()) return rawName
        if (categoryId != null) {
            val pair = CATEGORY_BY_ID[categoryId]
            if (pair != null && (rawName == pair.first || rawName == pair.second)) {
                return pair.second
            }
        }
        return CATEGORY_BY_ZH[rawName] ?: rawName
    }

    fun statsGroup(rawGroup: String): String {
        if (!isEnglish() || rawGroup.isBlank()) return rawGroup
        return STATS_GROUP_BY_ZH[rawGroup] ?: CATEGORY_BY_ZH[rawGroup] ?: rawGroup
    }

    fun brandStickerLabel(stickerKey: String, zhFallback: String): String {
        if (!isEnglish()) return zhFallback
        return STICKER_BY_KEY[stickerKey] ?: CATEGORY_BY_ZH[zhFallback] ?: zhFallback
    }

    fun merchantProductName(productId: String?, rawName: String): String {
        if (!isEnglish() || rawName.isBlank()) return rawName
        if (productId != null) {
            val pair = PRODUCT_BY_ID[productId]
            if (pair != null && (rawName == pair.first || rawName == pair.second)) {
                return pair.second
            }
        }
        return PRODUCT_BY_ZH[rawName] ?: rawName
    }

    fun eventIconLabel(glyph: GlyphKind, zhFallback: String): String {
        if (!isEnglish()) return zhFallback
        return EVENT_ICON_BY_GLYPH[glyph] ?: zhFallback
    }

    fun protectedDestination(dest: ProtectedDestination): String {
        if (!isEnglish()) return dest.displayName
        return when (dest) {
            ProtectedDestination.APP_LAUNCH -> "App Launch"
            ProtectedDestination.PROFILE_ACCOUNTS -> "Me & Accounts"
            ProtectedDestination.LEDGER -> "Ledger"
            ProtectedDestination.STATISTICS -> "Stats"
            ProtectedDestination.ALBUM -> "Album"
        }
    }

    fun eventRangeLabel(raw: String): String {
        if (!isEnglish()) return raw
        return when (raw) {
            "本月常驻" -> "Monthly"
            "长期" -> "Long-term"
            "长期事件" -> "Long-term"
            "默认常驻" -> "Default"
            else -> raw
        }
    }

    fun dateGroupLabel(raw: String): String {
        if (!isEnglish()) return raw
        return when (raw) {
            "今天" -> "Today"
            "昨天" -> "Yesterday"
            else -> {
                val m = ZH_MONTH_DAY_REGEX.matchEntire(raw)
                if (m != null) {
                    val month = m.groupValues[1].toIntOrNull() ?: return raw
                    val day = m.groupValues[2].toIntOrNull() ?: return raw
                    val monShort = MONTH_SHORT.getOrNull(month - 1) ?: return raw
                    "$monShort $day"
                } else {
                    raw
                }
            }
        }
    }

    private val ZH_MONTH_DAY_REGEX = Regex("^(\\d{1,2})月(\\d{1,2})日$")
    private val MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private val EVENT_ICON_BY_GLYPH: Map<GlyphKind, String> = mapOf(
        GlyphKind.DAILY_JOURNAL to "Daily",
        GlyphKind.SPARKLE_STAR to "Memo",
        GlyphKind.EVENT_TRIP to "Trip",
        GlyphKind.HOUSE_HOME to "Home",
        GlyphKind.FITNESS_DUMBBELL to "Fitness",
        GlyphKind.EVENT_STUDY to "Study",
        GlyphKind.EVENT_PET to "Pets",
        GlyphKind.EVENT_CAMERA to "Photo",
        GlyphKind.DINING_BOWL to "Food",
        GlyphKind.MONITOR_PC to "Tech",
        GlyphKind.GAMEPAD_PLAY to "Fun",
        GlyphKind.GIFT_SOCIAL to "Gifts",
    )

    private val STATS_GROUP_BY_ZH: Map<String, String> = mapOf(
        "餐饮美食" to "Food & Drink",
        "交通出行" to "Transit",
        "日常购物" to "Shopping",
        "休闲玩乐" to "Leisure",
        "运动健康" to "Health & Fitness",
        "厨房物品" to "Kitchen",
        "生活用品" to "Daily Goods",
        "生活缴费" to "Bills & Utilities",
        "人情往来" to "Social",
        "工资收入" to "Salary",
        "理财收益" to "Investments",
        "兼职副业" to "Side Income",
        "报销退款" to "Reimbursement",
    )

    private val CATEGORY_BY_ID: Map<String, Pair<String, String>> = mapOf(
        // Level 1 Expense
        "cat_dining" to ("餐饮" to "Dining"),
        "cat_drink" to ("饮品" to "Drinks"),
        "cat_snack" to ("零食" to "Snacks"),
        "cat_transit" to ("交通" to "Transit"),
        "cat_shopping" to ("购物" to "Shopping"),
        "cat_apparel" to ("服饰" to "Apparel"),
        "cat_leisure" to ("娱乐" to "Leisure"),
        "cat_fitness" to ("运动" to "Fitness"),
        "cat_kitchen" to ("厨房物品" to "Kitchen"),
        "cat_daily_goods" to ("生活用品" to "Daily Goods"),
        "cat_utilities" to ("生活缴费" to "Utilities"),
        "cat_digital" to ("数码" to "Tech"),
        "cat_medical" to ("医疗" to "Medical"),
        "cat_social" to ("人情" to "Social"),
        // Level 1 Income
        "cat_salary" to ("工资" to "Salary"),
        "cat_bonus" to ("奖金" to "Bonus"),
        "cat_invest" to ("理财" to "Invest"),
        "cat_side" to ("兼职" to "Side Job"),
        "cat_reimburse" to ("报销" to "Reimburse"),
        "cat_redpacket" to ("红包" to "Gift"),
        // Dining
        "cat_sub_breakfast" to ("早餐" to "Breakfast"),
        "cat_sub_bento" to ("盖饭/便当" to "Bento"),
        "cat_sub_canteen" to ("食堂" to "Canteen"),
        "cat_sub_noodle" to ("粉面" to "Noodles"),
        "cat_sub_hotpot" to ("火锅" to "Hotpot"),
        "cat_sub_bbq" to ("烧烤" to "BBQ"),
        "cat_sub_malatang" to ("麻辣烫" to "Malatang"),
        "cat_sub_stirfry" to ("炒菜/下馆子" to "Stir-fry"),
        "cat_sub_salad" to ("轻食沙拉" to "Salad"),
        "cat_sub_sushi" to ("日料/寿司" to "Sushi"),
        "cat_sub_dumpling" to ("饺子/馄饨" to "Dumplings"),
        "cat_sub_flatbread" to ("饼" to "Flatbread"),
        "cat_sub_pizza" to ("披萨" to "Pizza"),
        "cat_sub_mcd" to ("麦当劳" to "McDonald's"),
        "cat_sub_kfc" to ("肯德基" to "KFC"),
        "cat_sub_burgerking" to ("汉堡王" to "Burger King"),
        "cat_sub_wallace" to ("华莱士" to "Wallace"),
        "cat_sub_tastien" to ("塔斯汀" to "Tastien"),
        "cat_sub_haidilao" to ("海底捞" to "Haidilao"),
        // Drinks
        "cat_sub_coffee" to ("咖啡" to "Coffee"),
        "cat_sub_milk_tea" to ("奶茶" to "Milk Tea"),
        "cat_sub_sparkling" to ("气泡水" to "Sparkling"),
        "cat_sub_electrolyte" to ("电解质水" to "Electrolyte"),
        "cat_sub_cola" to ("可口可乐" to "Coca-Cola"),
        "cat_sub_pepsi" to ("百事可乐" to "Pepsi"),
        "cat_sub_ksf_tea" to ("康师傅冰红茶" to "Iced Tea"),
        "cat_sub_luckin" to ("瑞幸咖啡" to "Luckin"),
        "cat_sub_starbucks" to ("星巴克" to "Starbucks"),
        "cat_sub_cotti" to ("库迪咖啡" to "Cotti"),
        "cat_sub_heytea" to ("喜茶" to "Heytea"),
        "cat_sub_alittle" to ("一点点" to "Alittle Tea"),
        "cat_sub_mixue" to ("蜜雪冰城" to "Mixue"),
        "cat_sub_guming" to ("古茗" to "Guming"),
        "cat_sub_chabaidao" to ("茶百道" to "ChaPanda"),
        // Snacks
        "cat_sub_fruit" to ("鲜果切盘" to "Fruit"),
        "cat_sub_bakery" to ("烘焙甜点" to "Bakery"),
        "cat_sub_chips" to ("薯片膨化" to "Chips"),
        "cat_sub_nuts" to ("坚果炒货" to "Nuts"),
        "cat_sub_candy" to ("糖果巧克力" to "Candy"),
        "cat_sub_spicy_snack" to ("辣条卤味" to "Savory"),
        "cat_sub_icecream" to ("冰淇淋" to "Ice Cream"),
        "cat_sub_cookie" to ("饼干糕点" to "Cookies"),
        "cat_sub_haoxianglai" to ("好想来" to "Haoxianglai"),
        "cat_sub_zhaoyiming" to ("赵一鸣零食" to "ZhaoYiming"),
        // Transit
        "cat_sub_subway" to ("地铁" to "Metro"),
        "cat_sub_bus" to ("公交" to "Bus"),
        "cat_sub_taxi" to ("打车" to "Taxi"),
        "cat_sub_bike" to ("单车" to "Bike"),
        "cat_sub_hsr" to ("高铁" to "High-Speed Rail"),
        "cat_sub_train" to ("火车" to "Train"),
        "cat_sub_flight" to ("飞机" to "Flight"),
        "cat_sub_ship" to ("船舶" to "Ferry"),
        // Shopping
        "cat_sub_mart" to ("超市日用" to "Supermarket"),
        "cat_sub_parcel" to ("网购快递" to "Online"),
        "cat_sub_jd" to ("京东" to "JD.com"),
        "cat_sub_taobao" to ("淘宝" to "Taobao"),
        "cat_sub_pdd" to ("拼多多" to "PDD"),
        // Fitness
        "cat_sub_football" to ("足球" to "Football"),
        "cat_sub_basketball" to ("篮球" to "Basketball"),
        "cat_sub_badminton" to ("羽毛球" to "Badminton"),
        "cat_sub_pingpong" to ("乒乓球" to "Ping-Pong"),
        "cat_sub_swimming" to ("游泳" to "Swimming"),
        "cat_sub_running" to ("跑步" to "Running"),
        "cat_sub_gym" to ("健身房" to "Gym"),
        "cat_sub_cycling" to ("骑行" to "Cycling"),
        // Leisure
        "cat_sub_movie" to ("电影" to "Movies"),
        "cat_sub_game" to ("游戏" to "Games"),
        // Kitchen
        "cat_sub_pantry_staples" to ("柴米油盐" to "Pantry"),
        "cat_sub_fresh_produce" to ("生鲜蔬果" to "Produce"),
        "cat_sub_meat_egg" to ("肉蛋奶" to "Meat & Dairy"),
        "cat_sub_seasoning" to ("调味干货" to "Spices"),
        "cat_sub_cookware" to ("厨具餐具" to "Cookware"),
        // Daily Goods
        "cat_sub_skincare" to ("护肤用品" to "Skincare"),
        "cat_sub_toiletries" to ("洗护清洁" to "Toiletries"),
        "cat_sub_tissue_clean" to ("纸巾家清" to "Household"),
        "cat_sub_cosmetics" to ("个护美妆" to "Beauty"),
        "cat_sub_storage" to ("收纳日杂" to "Storage"),
        // Utilities
        "cat_sub_rent" to ("房租" to "Rent"),
        "cat_sub_water_elec_gas" to ("水电燃气" to "Water/Power"),
        "cat_sub_property_fee" to ("物业停车" to "HOA/Parking"),
        "cat_sub_telecom" to ("话费宽带" to "Mobile/Net"),
        "cat_sub_subscription" to ("会员订阅" to "Subscriptions"),
    )

    private val CATEGORY_BY_ZH: Map<String, String> = CATEGORY_BY_ID.values.associate { it } + mapOf(
        "便当" to "Bento",
        "炒菜" to "Stir-fry",
        "轻食" to "Salad",
        "日料" to "Sushi",
        "饺子" to "Dumplings",
        "汉堡" to "Burger",
        "电解质" to "Electrolyte",
        "冰红茶" to "Iced Tea",
        "瑞幸" to "Luckin",
        "蜜雪" to "Mixue",
        "鲜果" to "Fruit",
        "甜点" to "Bakery",
        "薯片" to "Chips",
        "坚果" to "Nuts",
        "糖果" to "Candy",
        "辣条" to "Savory",
        "饼干" to "Cookies",
        "赵一鸣" to "ZhaoYiming",
        "超市" to "Mart",
        "快递" to "Parcel",
    )

    private val STICKER_BY_KEY: Map<String, String> = mapOf(
        "sticker_breakfast" to "Breakfast",
        "sticker_bento" to "Bento",
        "sticker_canteen" to "Canteen",
        "sticker_noodle" to "Noodles",
        "sticker_hotpot" to "Hotpot",
        "sticker_bbq" to "BBQ",
        "sticker_malatang" to "Malatang",
        "sticker_stirfry" to "Stir-fry",
        "sticker_salad" to "Salad",
        "sticker_sushi" to "Sushi",
        "sticker_dumpling" to "Dumpling",
        "sticker_flatbread" to "Flatbread",
        "sticker_pizza" to "Pizza",
        "sticker_mcd" to "McDonald's",
        "sticker_kfc" to "KFC",
        "sticker_burgerking" to "BK",
        "sticker_wallace" to "Wallace",
        "sticker_tastien" to "Tastien",
        "sticker_haidilao" to "Haidilao",
        "sticker_burger" to "Burger",
        "sticker_coffee_generic" to "Coffee",
        "sticker_bubble_tea" to "Milk Tea",
        "sticker_sparkling_water" to "Sparkling",
        "sticker_electrolyte" to "Electrolyte",
        "sticker_cola" to "Coke",
        "sticker_pepsi" to "Pepsi",
        "sticker_ksf_iced_tea" to "Iced Tea",
        "sticker_luckin" to "Luckin",
        "sticker_starbucks" to "Starbucks",
        "sticker_cotti" to "Cotti",
        "sticker_heytea" to "Heytea",
        "sticker_alittle" to "Alittle",
        "sticker_mixue" to "Mixue",
        "sticker_guming" to "Guming",
        "sticker_chabaidao" to "ChaPanda",
        "sticker_fruit_bowl" to "Fruit",
        "sticker_bakery" to "Bakery",
        "sticker_chips" to "Chips",
        "sticker_nuts" to "Nuts",
        "sticker_candy" to "Candy",
        "sticker_spicy_snack" to "Savory",
        "sticker_icecream" to "Ice Cream",
        "sticker_cookie" to "Cookies",
        "sticker_haoxianglai" to "Haoxianglai",
        "sticker_zhaoyiming" to "ZhaoYiming",
        "sticker_subway" to "Metro",
        "sticker_bus" to "Bus",
        "sticker_taxi" to "Taxi",
        "sticker_bike" to "Bike",
        "sticker_hsr" to "HSR",
        "sticker_train" to "Train",
        "sticker_flight" to "Flight",
        "sticker_ship" to "Ferry",
        "sticker_mart" to "Mart",
        "sticker_parcel" to "Parcel",
        "sticker_jd" to "JD.com",
        "sticker_taobao" to "Taobao",
        "sticker_pdd" to "PDD",
        "sticker_football" to "Football",
        "sticker_basketball" to "Basketball",
        "sticker_badminton" to "Badminton",
        "sticker_pingpong" to "Ping-Pong",
        "sticker_swimming" to "Swim",
        "sticker_running" to "Run",
        "sticker_gym" to "Gym",
        "sticker_cycling" to "Cycle",
        "sticker_movie" to "Movie",
        "sticker_game" to "Game",
        "sticker_pantry_staples" to "Pantry",
        "sticker_fresh_produce" to "Produce",
        "sticker_meat_egg" to "Meat/Egg",
        "sticker_seasoning" to "Spices",
        "sticker_cookware" to "Cookware",
        "sticker_skincare" to "Skincare",
        "sticker_toiletries" to "Toiletries",
        "sticker_tissue_clean" to "Clean",
        "sticker_cosmetics" to "Beauty",
        "sticker_storage" to "Storage",
        "sticker_rent" to "Rent",
        "sticker_water_elec_gas" to "Utilities",
        "sticker_property_fee" to "Parking",
        "sticker_telecom" to "Telecom",
        "sticker_subscription" to "Sub",
    )

    private val PRODUCT_BY_ID: Map<String, Pair<String, String>> = mapOf(
        "prod_kfc_original" to ("吮指原味鸡" to "Original Chicken"),
        "prod_kfc_zinger" to ("香辣鸡腿堡" to "Zinger Burger"),
        "prod_kfc_twister" to ("老北京鸡肉卷" to "Dragon Twister"),
        "prod_kfc_tart" to ("葡式蛋挞" to "Egg Tart"),
        "prod_kfc_wings" to ("新奥尔良烤翅" to "Orleans Wings"),
        "prod_mcd_spicy" to ("麦辣鸡腿堡" to "McSpicy Burger"),
        "prod_mcd_double" to ("双层吉士堡" to "Double Cheeseburger"),
        "prod_mcd_fries" to ("薯条" to "Fries"),
        "prod_mcd_nuggets" to ("麦乐鸡" to "McNuggets"),
        "prod_luckin_coconut" to ("生椰拿铁" to "Coconut Latte"),
        "prod_luckin_americano" to ("标准美式" to "Americano"),
        "prod_luckin_velvet" to ("丝绒拿铁" to "Velvet Latte"),
        "prod_sbux_latte" to ("馥芮白 / 拿铁" to "Flat White / Latte"),
        "prod_sbux_americano" to ("冰美式" to "Iced Americano"),
        "prod_mixue_lemon" to ("冰鲜柠檬水" to "Fresh Lemonade"),
        "prod_mixue_icecream" to ("摩天脆脆冰淇淋" to "Soft Serve Cone"),
        "prod_mixue_boba" to ("珍珠奶茶" to "Boba Milk Tea"),
    )

    private val PRODUCT_BY_ZH: Map<String, String> = PRODUCT_BY_ID.values.associate { it }
}

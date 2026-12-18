package com.centlore.app.core.designsystem.util

import java.text.DecimalFormat
import kotlin.math.abs

/** 等宽数字特性（所有金额与百分比统一启用） */
const val TABULAR_NUMS = "tnum"

private val GroupedIntFormatter = DecimalFormat("#,##0")
private val GroupedDecFormatter = DecimalFormat("#,##0.00")

/** 将以「分」为单位的金额拆分为 (千分位整数串, 两位小数串)，如 342850 -> ("3,428", ".50") */
fun splitCentsFormatted(cents: Long): Pair<String, String> {
    val absCents = abs(cents)
    val yuan = absCents / 100
    val fen = absCents % 100
    val prefix = if (cents < 0) "-" else ""
    return "$prefix${GroupedIntFormatter.format(yuan)}" to ".${fen.toString().padStart(2, '0')}"
}

/** 格式化为带千分位与两位小数的金额，如 1286050 -> "12,860.50" */
fun formatCentsGrouped(cents: Long): String = GroupedDecFormatter.format(cents / 100.0)

/** 格式化为紧凑金额（整元省略 .00），如 486000 -> "4,860" */
fun formatCentsCompact(cents: Long): String {
    val absCents = abs(cents)
    val yuan = absCents / 100
    val fen = absCents % 100
    val prefix = if (cents < 0) "-" else ""
    val whole = "$prefix${GroupedIntFormatter.format(yuan)}"
    return if (fen == 0L) whole else "$whole.${fen.toString().padStart(2, '0')}"
}

/** 格式化千分位整数，如 8020 -> "8,020" */
fun formatWholeGrouped(yuan: Long): String = GroupedIntFormatter.format(yuan)

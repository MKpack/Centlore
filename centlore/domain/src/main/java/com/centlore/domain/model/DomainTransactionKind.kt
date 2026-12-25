package com.centlore.domain.model

// 账单收支语义类型（转账独立分类，严禁计入支出或收入统计）
enum class DomainTransactionKind {
    EXPENSE,    // 支出
    INCOME,     // 收入
    TRANSFER,   // 账户间转账
}

# Centlore 数据库与本地存储设计文档

> **数据库引擎**：Room `2.6.1` + SQLCipher `4.6.1`（整库 AES-256 加密）  
> **数据库文件名**：`centlore_encrypted.db`（当前 Schema 版本：`version = 7`，共 9 张结构化表）  
> **密钥管理**：Android Keystore（AES-256-GCM）托管 256-bit 随机数据库密钥，零硬编码密码。  
> **金额精度**：全库所有金额字段均采用 `Long` 整数分（`Cents`），杜绝浮点精度误差。

---

## 1. 整体 ER 关系图

```mermaid
erDiagram
    accounts ||--o{ transactions : "accountId (SET NULL)"
    life_events ||--o{ transactions : "eventId (SET NULL)"
    categories ||--o{ transactions : "categoryId (SET NULL)"
    transactions ||--o{ transaction_items : "transactionId (CASCADE)"
    transactions ||--o{ transaction_attachments : "transactionId (CASCADE)"

    accounts {
        TEXT id PK
        TEXT name
        TEXT onboardingName
        TEXT subtitle
        TEXT glyphKey
        TEXT toneKey
        INTEGER balanceCents
        INTEGER onboardingBalanceCents
        INTEGER showInOnboarding
        INTEGER sortOrder
        INTEGER createdAtEpochMs
    }

    life_events {
        TEXT id PK
        TEXT name
        INTEGER isDefault
        TEXT dateLocationSubtitle
        TEXT glyphKey
        TEXT toneKey
        INTEGER budgetCents
        INTEGER durationDays
        INTEGER createdAtEpochMs
    }

    categories {
        TEXT id PK
        TEXT name
        TEXT kind
        TEXT statsGroup
        TEXT glyphKey
        TEXT toneKey
        INTEGER isPreset
        INTEGER sortOrder
        INTEGER isArchived
        INTEGER createdAtEpochMs
    }

    transactions {
        TEXT id PK
        TEXT title
        TEXT kind
        TEXT categoryId FK
        TEXT categoryName
        TEXT statsGroup
        TEXT glyphKey
        TEXT toneKey
        TEXT accountId FK
        TEXT accountName
        TEXT targetAccountId
        TEXT eventId FK
        INTEGER amountCents
        INTEGER timestampEpochMs
        TEXT timeOrDateLabel
        TEXT dateGroupLabel
        INTEGER isToday
        INTEGER inCurrentMonth
        TEXT note
    }

    transaction_items {
        TEXT id PK
        TEXT transactionId FK
        TEXT name
        INTEGER quantity
        INTEGER unitPriceCents
        INTEGER subtotalCents
        TEXT note
        INTEGER sortOrder
    }

    transaction_attachments {
        TEXT id PK
        TEXT transactionId FK
        TEXT relativePath
        TEXT caption
        INTEGER sortOrder
        INTEGER createdAtEpochMs
    }
```

---

## 2. 六张核心表详细设计

### 表 1：`accounts`（各个账户余额表）
记录用户的支付渠道与资金账户及其实时余额。

| 字段名 | 类型 | 约束 / 索引 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `TEXT` | `PRIMARY KEY` | 账户唯一标识（如 `wechat`、`alipay`、`cmb`、`cash`） |
| `name` | `TEXT` | `NOT NULL` | 账户展示名（如「微信支付」「招商银行储蓄卡」） |
| `onboardingName` | `TEXT` | `NOT NULL` | 首次引导页简称（如「微信零钱」「招商银行」） |
| `subtitle` | `TEXT` | `NOT NULL` | 副标题说明（如「零钱 · 默认支付」「尾号 4821」） |
| `glyphKey` | `TEXT` | `NOT NULL` | 图标枚举键 |
| `toneKey` | `TEXT` | `NOT NULL` | 花盘粉彩色系键 |
| `balanceCents` | `INTEGER` | `NOT NULL` | 当前实时余额（单位：分，记账/删账时事务内原子增减） |
| `onboardingBalanceCents` | `INTEGER` | `NOT NULL` | 初始引导录入余额（单位：分） |
| `showInOnboarding` | `INTEGER` | `NOT NULL` | 是否在首次引导余额页展示（布尔值） |
| `sortOrder` | `INTEGER` | `NOT NULL` | 列表排序权重 |
| `createdAtEpochMs` | `INTEGER` | `NOT NULL` | 创建时间戳（毫秒） |

---

### 表 2：`life_events`（用户定义的专属事件表）
回答 **“这笔钱是在哪件生活事件 / 场景下花的”**（例如「我的日常」「毕业旅行」「健身计划」「组装电脑」）。用户可自由新增任意专属事件，不采用动态建表。

| 字段名 | 类型 | 约束 / 索引 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `TEXT` | `PRIMARY KEY` | 事件唯一标识（默认事件固定为 `ev_default`） |
| `name` | `TEXT` | `NOT NULL` | 事件名称 |
| `isDefault` | `INTEGER` | `NOT NULL` | 是否为默认常驻日常事件 |
| `dateLocationSubtitle` | `TEXT` | `NOT NULL` | 时间区间与地点/说明（如「10月18日 — 10月24日 · 大理 & 丽江」） |
| `glyphKey` | `TEXT` | `NOT NULL` | 花盘图标键 |
| `toneKey` | `TEXT` | `NOT NULL` | 花盘粉彩色系键 |
| `budgetCents` | `INTEGER` | `NOT NULL` | 事件预算上限（单位：分） |
| `durationDays` | `INTEGER` | `NOT NULL` | 事件持续天数（用于计算日均花销） |
| `createdAtEpochMs` | `INTEGER` | `NOT NULL` | 创建时间戳（毫秒） |

---

### 表 3：`categories`（预置与用户可扩展分类表）
回答 **“这笔钱花在了什么消费类型上”**（系统预置通勤、餐饮、购物、娱乐、居家、医疗、人情、运动、数码、工资等，并支持用户持续新增自定义分类）。与表 2 正交：一笔账单可同时属于一个事件和一个分类。

| 字段名 | 类型 | 约束 / 索引 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `TEXT` | `PRIMARY KEY` | 分类唯一标识（如 `cat_dining`、`cat_transit`、`cat_custom_...`） |
| `name` | `TEXT` | `NOT NULL` | 分类名称（如「餐饮」「通勤」「宠物」） |
| `kind` | `TEXT` | `NOT NULL`, 复合索引 | 适用类型：`EXPENSE` / `INCOME` |
| `statsGroup` | `TEXT` | `NOT NULL` | 统计页一级归类（如「餐饮美食」「交通出行」「日常购物」「居住生活」） |
| `glyphKey` | `TEXT` | `NOT NULL` | 花盘图标键 |
| `toneKey` | `TEXT` | `NOT NULL` | 花盘色系键 |
| `isPreset` | `INTEGER` | `NOT NULL` | 是否为系统预置项（`1` 预置 / `0` 用户自定义） |
| `sortOrder` | `INTEGER` | `NOT NULL`, 复合索引 | 排序权重 |
| `isArchived` | `INTEGER` | `NOT NULL`, 复合索引 | 软归档标记（删除分类时置 `1` 而非物理删除，保护历史账单） |
| `createdAtEpochMs` | `INTEGER` | `NOT NULL` | 创建时间戳（毫秒） |

- **索引**：`INDEX (kind, isArchived, sortOrder)`

---

### 表 4：`transactions`（主账单大表）
记录全部收支账单。**以本表 `amountCents`（实付金额）作为唯一统计与余额扣减口径**。

| 字段名 | 类型 | 约束 / 索引 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `TEXT` | `PRIMARY KEY` | 账单唯一标识 |
| `title` | `TEXT` | `NOT NULL` | 账单标题 / 摘要 |
| `kind` | `TEXT` | `NOT NULL` | `EXPENSE`（支出）/ `INCOME`（收入） |
| `categoryId` | `TEXT` | `FK -> categories(id) ON DELETE SET NULL`, `INDEX` | 关联表 3 分类 ID |
| `categoryName` | `TEXT` | `NOT NULL` | 分类名称快照（即使分类归档/删除也能稳定展示） |
| `statsGroup` | `TEXT` | `NOT NULL` | 统计归属分组 |
| `glyphKey` | `TEXT` | `NOT NULL` | 图标快照 |
| `toneKey` | `TEXT` | `NOT NULL` | 色系快照 |
| `accountId` | `TEXT` | `FK -> accounts(id) ON DELETE SET NULL`, `INDEX` | 关联表 1 支付/入账账户 ID |
| `accountName` | `TEXT` | `NOT NULL` | 账户名称快照 |
| `targetAccountId` | `TEXT` | `NULLABLE` | 预留字段：账户间互转时的目标账户 ID |
| `eventId` | `TEXT` | `FK -> life_events(id) ON DELETE SET NULL`, `INDEX` | 关联表 2 所属生活事件 ID |
| `amountCents` | `INTEGER` | `NOT NULL` | 实付/实收金额（单位：分） |
| `timestampEpochMs` | `INTEGER` | `NOT NULL`, `INDEX` | 账单发生时间戳（用于倒序与按月范围查询） |
| `timeOrDateLabel` | `TEXT` | `NOT NULL` | 展示时间标签（如 `09:18`、`10月18日`） |
| `dateGroupLabel` | `TEXT` | `NOT NULL` | 账目页分组日期标题（如 `今天 · 11月18日`） |
| `isToday` | `INTEGER` | `NOT NULL` | 是否当日账单 |
| `inCurrentMonth` | `INTEGER` | `NOT NULL` | 是否归入当月统计 |
| `note` | `TEXT` | `NOT NULL` | 补充备注 |

---

### 表 5：`transaction_items`（账单内部点单/商品明细表）
记录单笔账单内部可能存在的多个子项（如聚餐点菜明细、超市小票逐件商品）。与表 4 为 `N : 1` 关系；允许明细小计之和与表 4 实付金额存在优惠差额（如满减券）。

| 字段名 | 类型 | 约束 / 索引 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `TEXT` | `PRIMARY KEY` | 明细项唯一标识 |
| `transactionId` | `TEXT` | `FK -> transactions(id) ON DELETE CASCADE`, 复合索引 | 所属主账单 ID（删主账单自动级联清理） |
| `name` | `TEXT` | `NOT NULL` | 菜品 / 商品名称 |
| `quantity` | `INTEGER` | `NOT NULL` | 数量（默认 `1`） |
| `unitPriceCents` | `INTEGER` | `NOT NULL` | 单价（单位：分） |
| `subtotalCents` | `INTEGER` | `NOT NULL` | 小计（单位：分，默认 `unitPriceCents * quantity`） |
| `note` | `TEXT` | `NOT NULL` | 规格/备注（如「去冰少糖」） |
| `sortOrder` | `INTEGER` | `NOT NULL`, 复合索引 | 明细展示顺序 |

- **索引**：`INDEX (transactionId, sortOrder)`

---

### 表 6：`transaction_attachments`（账单关联图片地址表）
记录单笔账单关联的多张小票、餐食或商品图片。

| 字段名 | 类型 | 约束 / 索引 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `TEXT` | `PRIMARY KEY` | 附件唯一标识 |
| `transactionId` | `TEXT` | `FK -> transactions(id) ON DELETE CASCADE`, 复合索引 | 所属主账单 ID（删主账单自动级联清理） |
| `relativePath` | `TEXT` | `NOT NULL` | 相对路径（格式：`attachments/yyyy-MM/<uuid>.jpg`） |
| `caption` | `TEXT` | `NOT NULL` | 图片说明（可选） |
| `sortOrder` | `INTEGER` | `NOT NULL`, 复合索引 | 展示顺序 |
| `createdAtEpochMs` | `INTEGER` | `NOT NULL` | 添加时间戳（毫秒） |

- **索引**：`INDEX (transactionId, sortOrder)`
- **图片存储策略（重要）**：不直接存系统相册的 `content://` 临时 URI。选图后统一压缩并拷贝至 App 私有目录 `filesDir/attachments/yyyy-MM/<uuid>.jpg`（由 `AttachmentStorageManager` 管理），使物理文件与业务事件解耦：账单修改归属事件或标题时无需搬移文件，同时避免单目录文件过多与权限失效裂图。

---

## 3. DataStore 轻量配置存储

除上述 6 张 SQL 表外，轻量级偏好与安全元数据存于两份 Jetpack DataStore（Preferences）：

| 文件名 | 存储内容 |
| :--- | :--- |
| `centlore_user_prefs` | 用户昵称、头像路径、默认事件名、月度预算、待还账单基数、引导完成标记、主题模式（浅色/深色/跟随系统）、精选 HCT 色板、自定义色相、Android 12+ 动态取色开关 |
| `centlore_security_prefs` | 经 Android Keystore（AES-256-GCM）加密后的数据库密钥密文、PBKDF2WithHmacSHA256 数字密码盐与哈希（12 万次迭代）、生物识别开关、受保护页面清单、失败次数与锁定截止时间 |

---

## 4. 事务一致性与备份导出策略

- **原子事务（`@Transaction` / `withTransaction`）**：
  - **记一笔**：在同一事务内原子写入 `transactions` + `transaction_items` + `transaction_attachments` 并按支出/收入更新 `accounts.balanceCents`。
  - **删一笔**：在同一事务内删除主账单（外键级联清理明细与图片记录）并精确回滚原账户余额。
- **备份导出与导入性能**：
  - 推荐使用 **口令加密 JSON/Gzip 快照（`.clbak`）+ 打包 `attachments/` 图片目录**，跨设备换机与表版本演进完全兼容；
  - 批量导入时包裹在单个 `database.withTransaction` 内分块（500~1000 条/批）执行批量 `insertAll`，2 万条记录耗时约 `200ms ~ 500ms`。

---

## 5. Schema v7 已落地演进：9 表全量结构化 + 通称/门店/商品三层模型

> 对应产品定义详见根目录 [centlore_v1.0_产品文档.md](../../centlore_v1.0_产品文档.md) 附录 D。本设计已在 Room `version = 7`（`MIGRATION_6_7` 非破坏性迁移）中完整实现。

### 5.1 核心结构升级
1. **彻底移除 DataStore `|` 拼接集合字段**：原先存于 `centlore_user_prefs` 的 `quickTemplatesSerialized`、`customEventIconsSerialized` 已移除并拆分为独立结构化表（表 8 `quick_templates`、表 9 `custom_event_icons`），DataStore 仅保留单值轻量配置。
2. **`categories`（表 3）新增 `nodeType` 字段**：区分 `CATEGORY`（一级大类）、`GENERIC`（二级通称，如粉面/盖饭/烧烤）、`MERCHANT`（二级门店/连锁品牌，如肯德基/麦当劳/瑞幸/星巴克/蜜雪冰城）。
3. **新增表 7 `merchant_products`（门店商品菜单表）**：
   - 主键 `id`，外键 `merchantCategoryId -> categories(id) ON DELETE CASCADE`；
   - 字段包含 `name`、`defaultPriceCents`（可选参考单价）、`stickerKind`、`stickerValue`、`usageCount`（点单频次自动递增）、`lastUsedAtEpochMs`、`isPreset`、`isArchived`。
   - 复合索引：`INDEX (merchantCategoryId, usageCount, lastUsedAtEpochMs)`，实现门店商品按点单频次自动置顶。
4. **`transaction_items`（表 5）新增 `productId` 可空外键**：关联 `merchant_products(id) ON DELETE SET NULL`，同时承载「购物拆账清单」与「门店具体点单（在 KFC 点了什么）」；仍以 `transactions.amountCents` 为唯一实付统计口径。
5. **新增表 8 `quick_templates`（长按快捷记账模板表）**：结构化保存模板标题、副标题、分类名、账户名、金额分、图标贴纸与排序权重。
6. **新增表 9 `custom_event_icons`（自定义事件图标表）**：结构化保存用户自定义的 Emoji/单字或本地裁切相册事件图标。
7. **加密备份 `.centlore` v1（`EncryptedBackupRepository`）**：全量打包全部 9 张 Room 表快照、DataStore 配置与可选本地媒体目录（`attachments/`、`event_photos/`、`stickers/`、`avatars/`），使用 PBKDF2-HMAC-SHA256（210,000 次迭代）+ AES-256-GCM 端到端加密。


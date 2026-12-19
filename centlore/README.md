# Centlore（厘录）

> **日计不足，岁计有余** —— 一款基于 Material 3 Expressive 设计语言与事件驱动记账理念的本地加密 Android 个人记账应用。

---

## 产品特性

### 1. 生活事件驱动记账（Life-Event Bookkeeping）
- 除了默认常驻的「我的日常」账本外，支持随时创建独立生活事件（如「毕业旅行」「健身计划」「组装电脑」），独立跟踪事件预算、日均花销与专属流水。
- **二维正交归类**：每一笔账单同时关联「所属生活事件」与「消费分类（预置通勤、餐饮等，支持用户持续新增自定义分类）」，既能按月看全局消费结构，也能按事件复盘专项花销。
- **精细账单与多账户管理**：支持主账单下挂载多条点单/商品明细与多张本地关联小票/照片；添加账户须填写初始余额并实时计入总资产，支持多币种符号切换（含无符号模式）、同银行多卡备注/尾号区分，以及 8 家主流银行专属几何矢量 Logo 与自定义银行扩展。

### 2. Material 3 Expressive 视觉与动态主题系统
- 采用 Jetpack Compose + `MaterialExpressiveTheme` + `MotionScheme.expressive()` 物理弹簧动效体系。
- **6 套精选 HCT 70/20/10 双模式色板**（晨雾青瓷、暖阳陶土、海盐钴蓝、林间青柚、无花果梅、琥珀暖金）+ **360° 连续色相自定义种子色** + **Android 12+ Material You 壁纸动态取色**。
- 全页面支持 **浅色 / 深色 / 跟随系统** 实时切换（深色模式采用微色相深底 `#101716`，拒绝刺眼纯黑）。
- **标志性 M3E 组件**：物理票根缺口卡片（`TicketNotchCard`）、官方日期波浪进度条（`LinearWavyProgressIndicator`）、八瓣花盘图标容器（`FlowerDiscIcon`）、脱离式悬浮胶囊导航栏、共享元素过渡，以及独立的「设置你的信息 + 头像局部裁剪」首登引导体验（昵称必填不可跳过，选图后支持缩放拖拽裁剪并落地私有存储）。

### 3. 本地整库加密与页面级隐私锁
- **SQLCipher AES-256 整库加密**：本地 6 表 SQLite 数据库全程加密，256-bit 随机密钥由 Android Keystore（AES-256-GCM）硬件级托管。
- **自定义数字密码 + 生物识别解锁**：支持 4–6 位数字密码（PBKDF2WithHmacSHA256 12 万次迭代 + 随机盐 + 5 次输错冷却锁定）与 `BiometricPrompt` 指纹/面容验证，可按页面粒度保护「个人与账户」「账目明细」「统计报表」「事件详情」等敏感页面。

---

## 工程架构（3 模块 Clean Architecture + MVVM）

```text
centlore/
├── app/                         # Android UI、Compose 页面、Feature ViewModel、导航与装配入口
│   └── src/main/java/com/centlore/app/
│       ├── core/designsystem/   # M3E 主题、HCT 调色板、异形组件、动效规范
│       ├── core/data/           # SSOT 响应式 UI 状态门面（直连 Room + DataStore Flow）
│       ├── feature/             # 按业务拆分的页面包（welcome / onboarding / home / ledger / statistics / event / record / profile / theme / security）
│       └── navigation/          # 共享元素与弹簧过渡路由中心
├── domain/                      # 纯 Kotlin JVM 模块（零 Android 依赖，可独立剥离与极速单测）
│   └── src/main/java/com/centlore/domain/
│       ├── model/               # 领域模型（一类一文件）
│       ├── repository/          # 抽象仓库接口
│       └── usecase/             # 核心业务规则用例
├── data/                        # Android Library（实现类全部 internal 封装，隔离外部直连）
│   └── src/main/java/com/centlore/data/
│       ├── crypto/              # Android Keystore AES-GCM / DB 密钥托管 / PBKDF2 PIN 哈希
│       ├── local/db/            # Room + SQLCipher 6 表 Entity、DAO、数据库与预置种子数据
│       ├── local/prefs/         # Jetpack DataStore 轻量配置与安全元数据
│       ├── local/storage/       # 账单图片私有目录分桶管理器（attachments/yyyy-MM/<uuid>.jpg）
│       ├── biometric/           # AndroidX BiometricPrompt 封装
│       ├── repository/          # 仓库实现（含原子事务记账与删账回滚）
│       └── di/                  # CentloreDataContainer 应用级依赖容器
└── docs/
    └── DATABASE_DESIGN.md       # 6 表数据库 ER 图、字段规范与加密存储设计文档
```

> 详细的 6 表结构、索引、外键级联规则、图片路径策略与加密方案请参阅 [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md)。

---

## 技术栈

- **语言与构建**：Kotlin `2.0.21` · Gradle Kotlin DSL · KSP `2.0.21-1.0.28` · JVM 17
- **UI 框架**：Jetpack Compose · Material 3 Expressive (`1.5.0-alpha04`) · `androidx.graphics:graphics-shapes` · Navigation Compose
- **国际化（i18n）**：全量界面文案与 UI 枚举统一收敛至 `app/src/main/res/values/strings.xml`（`@StringRes` / `stringResource`），后续仅需补充 `res/values-en/strings.xml` 即可无缝支持英文模式
- **本地存储与加密**：Room `2.6.1` · `net.zetetic:sqlcipher-android:4.6.1` · Jetpack DataStore `1.1.1` · Android Keystore
- **身份安全**：AndroidX Biometric `1.1.0` · PBKDF2WithHmacSHA256

---

## 快速构建与测试

```bash
# 运行纯 Kotlin :domain 单元测试
./gradlew :domain:test

# 编译全部模块（:domain + :data + :app）
./gradlew :domain:test :data:assembleDebug :app:assembleDebug
```

- **最低支持版本**：Android 8.0（API 26）
- **目标版本**：Android 16（compileSdk / targetSdk 36）

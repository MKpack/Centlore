# Centlore 技术架构与开发文档

本文档汇总 Centlore Android 客户端的工程模块划分、依赖注入、安全加密、备份协议以及构建测试命令。产品功能介绍请参阅仓库根目录 [README.md](../../README.md)，数据库 9 表 Schema 详情请参阅 [DATABASE_DESIGN.md](DATABASE_DESIGN.md)。

---

## 1. 工程架构（3 模块 Clean Architecture + MVVM + Hilt）

```text
centlore/
├── domain/                          # 纯 Kotlin JVM 模块（零 Android 依赖，可独立剥离与极速单测）
│   └── src/main/java/com/centlore/domain/
│       ├── model/                   # 领域模型（AccountRecord / LifeEventRecord / CategoryRecord / MerchantProductRecord / TransactionRecord / TransactionItemRecord / TransactionAttachmentRecord / QuickTemplateRecord / CustomEventIconRecord / MediaModels / LedgerDomainSnapshot / BackupModels / SecurityLockSettings）
│       ├── repository/              # 抽象仓储契约（LedgerDataRepository / UserPreferencesRepository / MediaRepository / SecurityLockRepository / BackupRepository）
│       └── usecase/                 # 核心业务用例（ObserveLedgerDomainSnapshotUseCase / SubmitTransactionUseCase / ManageAccountUseCase / ManageEventUseCase / ManageCategoryAndProductUseCase / ManageQuickTemplateUseCase / RecordTransactionUseCase / ComputeAssetsSummaryUseCase / ConfigurePinLockUseCase / VerifyPageAccessUseCase）
│
├── data/                            # Android Library（实现类严格 internal 封装，通过 Hilt DataModule 暴露 :domain 接口）
│   └── src/main/java/com/centlore/data/
│       ├── crypto/                  # Android Keystore AES-256-GCM 密钥托管 / DB 256-bit 随机密码 / PBKDF2-HMAC-SHA256 PIN 哈希
│       ├── local/db/                # Room 2.6.1 + SQLCipher 4.6.1（9 张核心表，Schema v7 + 非破坏性迁移）
│       ├── local/prefs/             # Jetpack DataStore（仅存单值轻量偏好、主题与安全元数据，彻底无集合序列化）
│       ├── local/storage/           # AttachmentStorageManager（attachments/yyyy-MM/<uuid>.ext 分桶存储）
│       ├── backup/                  # EncryptedBackupRepository（.centlore v1 AES-256-GCM + PBKDF2 加密归档导入导出）
│       ├── biometric/               # CentloreBiometricAuthenticator（AndroidX BiometricPrompt 封装）
│       ├── repository/              # RoomLedgerDataRepository（内部维护 9 表热 StateFlow 缓存） / DataStoreUserPreferencesRepository（热 StateFlow 缓存） / LocalMediaRepositoryImpl（EXIF/MediaStore 拍摄时间提取 + FileProvider 私有拍照 + 本地相册管理） / LocalSecurityLockRepository
│       └── di/                      # Hilt DataModule (@InstallIn(SingletonComponent::class))
│
└── app/                             # 纯 UI 展示层（零 core/data 包，所有 @HiltViewModel 直接注入 :domain 接口与 UseCase）
    └── src/main/java/com/centlore/app/
        ├── core/designsystem/       # M3E 动态 HCT 调色板、异形组件、通用裁剪编辑器、图标矢量库、物理弹簧动效
        ├── core/model/              # 纯 UI 展示模型与无状态格式化/映射函数（LedgerUiPresentationMapper）
        ├── feature/                 # 按功能域拆分的页面与 @HiltViewModel：
        │   ├── welcome/             # 欢迎页（含从 .centlore 备份恢复入口）
        │   ├── onboarding/          # 三步连贯引导（个人信息与头像裁剪 / 初始账户 / 默认事件）
        │   ├── home/                # 首页总览（日常 & 事件视角、最近记录、最近事件、生活相册）
        │   ├── ledger/              # 账目明细、日程预占用日历、账单详情与独立购物清单页
        │   ├── statistics/          # 月/年趋势统计、按分类/按事件双维排行与门店单品下钻图鉴
        │   ├── memories/            # 相册（Apple Wallet NFC 叠卡 & 时间进度线）
        │   ├── event/               # 事件详情（相册/账目/统计三视图、创意色带票根）
        │   ├── record/              # 活体上滑记账抽屉（3 层大类→通称/门店→门店菜单 + 购物拆账）
        │   ├── category/            # 分类、通称/门店类型与门店商品菜单管理
        │   ├── profile/             # 个人与账户管理、偏好设置、快捷模板、自定义事件图标
        │   ├── security/            # ProtectedPageGate 守卫与隐私安全锁设置页
        │   ├── backup/              # 加密导出与三步式恢复界面（SAF 文档读写）
        │   └── theme/               # 6 套 HCT 色板、360° 自定义色相与 Material You 动态取色
        └── navigation/              # CentloreNavHost + MainTabsPagerShell + MainTabsViewModel
```

### 关键架构决策
1. **严格的 `app -> domain <- data` 边界（零 `app/core/data`）**：`app` 层已彻底移除 `CentloreLedgerStore`、`CentloreLocalMediaStore` 及整个 `core/data/` 包。全部数据访问、文件 I/O、EXIF 提取、私有相机目录与热流缓存（`StateFlow` `SharingStarted.Eagerly`）完全下沉至 `:data`；全部业务规则收口至 `:domain` UseCase；每个页面的 `@HiltViewModel` 仅按需注入 `:domain` 仓储接口与 UseCase。
2. **结构化落库替代字符串拼接**：所有集合型配置（快捷模板、自定义事件图标、二级通称/门店分类、门店商品菜单）全部迁移至 Room 9 张结构化表中，DataStore 仅保留单值轻量配置。
3. **写操作同步可等待（Suspend Consistency）**：核心记账 `recordTransactionSuspend` 与清单更新 `replaceTransactionItemsSuspend` 均为挂起事务，彻底消除主账单未落库前写入子明细引发的外键竞态。

---

## 2. 安全存储与隐私保护架构

### 2.1 SQLCipher AES-256 整库加密
- 数据库文件：`centlore_encrypted.db`（Room `version = 7`）。
- 首次初始化时由 `SecureRandom` 生成 256-bit 随机数据库密钥，经 **Android Keystore（AES-256-GCM，硬件级保护）** 加密后仅将密文与 IV 保存在私有 DataStore 中，代码中零硬编码密钥。

### 2.2 页面级安全锁（数字密码 + 生物识别）
- **数字密码（4–6 位）**：使用 `PBKDF2WithHmacSHA256`（120,000 次迭代 + 16 字节随机盐）存储摘要；连续 5 次输入错误自动触发指数退避冷却锁定。
- **生物识别**：基于 `androidx.biometric:biometric` 封装 `CentloreBiometricAuthenticator`，支持指纹/面容快速解锁，失败可无缝回退至数字密码。
- **守卫粒度**：通过 `ProtectedPageGate` 按需保护 `APP_LAUNCH`（启动应用）、`PROFILE_ACCOUNTS`（个人与账户）、`LEDGER`（账目明细）、`STATISTICS`（统计报表）、`EVENT_DETAIL`（事件详情）。

---

## 3. `.centlore` 加密备份协议（v1）

导出文件采用自描述二进制信封 + 端到端认证加密（AEAD）：

```text
[8 bytes]  Magic Header: "CNTLBKP1"
[2 bytes]  Version: 0x0001 (Big-Endian)
[16 bytes] Random Salt (for PBKDF2)
[12 bytes] Random IV (for AES-GCM)
[4 bytes]  PBKDF2 Iterations: 210,000 (Big-Endian)
[N bytes]  AES-256-GCM Ciphertext + 16-byte Auth Tag (AAD = 前 42 字节 Header)
```

- **密钥派生**：用户自定义密钥（≥ 6 字符）+ 16 字节随机盐 → `PBKDF2WithHmacSHA256`（210,000 轮）→ 256-bit AES 密钥。
- **明文载荷**：标准 ZIP 归档，内含 `manifest.json`、`database.json`（全部 9 张 Room 表的完整快照）、`preferences.json`（用户资料与主题外观），以及可选的 `media/`（账单附件、事件独立生活照、自定义贴纸与头像）。
- **防篡改与原子恢复**：Header 作为 GCM AAD 参与认证，任何单字节篡改或错误密码均在校验阶段直接拒绝；恢复时在单一 Room 事务内原子清空并按外键拓扑顺序回填全部 9 表，并自动刷新本地媒体索引。

---

## 4. 技术栈

- **语言与构建**：Kotlin `2.0.21` · AGP `8.12.1` · Gradle `8.13` · KSP `2.0.21-1.0.28` · JVM `17`
- **依赖注入**：Dagger Hilt `2.52` · `androidx.hilt:hilt-navigation-compose:1.2.0`
- **UI 框架**：Jetpack Compose · Material 3 Expressive (`1.5.0-alpha04`) · `androidx.graphics:graphics-shapes` · Navigation Compose
- **持久化与安全**：Room `2.6.1` · `net.zetetic:sqlcipher-android:4.6.1` · Jetpack DataStore `1.1.1` · AndroidX Biometric `1.1.0`
- **国际化（i18n）**：全量界面文案收敛至 `app/src/main/res/values/strings.xml`（`@StringRes` / `stringResource`）
- **SDK 要求**：`minSdk = 26`（Android 8.0） · `compileSdk = targetSdk = 36`（Android 16）

---

## 5. 构建、测试与发布签名

```bash
cd centlore

# 1. 运行纯 Kotlin :domain 单元测试
./gradlew :domain:test

# 2. 全量编译 Debug（:domain + :data + :app）
./gradlew :domain:test :data:assembleDebug :app:assembleDebug

# 3. 打包正式签名 Release APK（需本地已配置 keystore/centlore.jks 与 keystore.properties，均在 .gitignore 中）
./gradlew :app:assembleRelease
```

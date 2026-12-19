# centlore — Material 3 Expressive 最终 UI 交付文档（v3.2）

面向 **Android 原生 Jetpack Compose (`material3:1.4+` + `graphics-shapes:1.0.1`)** 的全量高保真设计交付，遵循 `m3-expressive-designer` 最新规范：**大块异形单屏 ≤ 1 处（有机流体 / 物理票根缺口）+ 外规内异（规整圆角容器内统一 8 瓣花盘图标 `FlowerDiscIcon`）+ 晨雾青瓷（Nordic Teal）HCT 70/20/10 双模式色板**。

---

## 1. 全量界面清单（20 张 3x 高清交付图 · `1170 × 2532 px`，严格对齐 PRD v1.0 最新修订）

| 序号 | 页面 / 弹窗名称 | 交付图 | HTML 源码 | 核心形态与 PRD v1.0 对应点 |
| :--- | :--- | :--- | :--- | :--- |
| 01 | 欢迎页 | [01_欢迎页.png](./01_欢迎页.png) | [01_welcome.html](./src/01_welcome.html) | `OrganicBlobShape` + `cent` × `lore` + 竖排庄子引言 + 底部「从备份恢复」 |
| 02 | 设置你的信息 | [02_个人资料.png](./02_个人资料.png) | [02_profile.html](./src/02_profile.html) | 去掉「第 1 步」标签、主标题「设置你的信息」+ **昵称默认为空、最多 50 字且不可跳过（带字数计数）** + 精致相机角标 |
| 02a | 头像裁剪 | [02a_头像裁剪.png](./02a_头像裁剪.png) | [02a_avatar_crop.html](./src/02a_avatar_crop.html) | 全视口暗房裁剪页：初始完整居中显示原图，支持双指放大（6x）/双击缩放/拖动 + `Cookie8Sided` 轮廓框 |
| 03 | 填写初始余额（步骤 2/3） | [03_初始余额.png](./03_初始余额.png) | [03_balance.html](./src/03_balance.html) | **初始零账户空态** + **M3E 对称波浪框总资产**（12 位缩字号 + 花盘币种选择抽屉）+ 列表行只读展示（点击进入编辑抽屉修改/删除）+ 满宽 `+ 添加账户` |
| 04 | 创建你的默认事件（步骤 3/3） | [04_创建你的默认事件.png](./04_创建你的默认事件.png) | [04_default_event.html](./src/04_default_event.html) | `Cookie8Sided` 默认事件徽章 + 推荐胶囊 + `开始记账` CTA |
| 05 | 首页 · 我的日常（浅色） | [05_首页.png](./05_首页.png) | [05_home.html](./src/05_home.html) | 默认 `我的日常 ⌄` + 隐私小眼睛 + 票根总览（本月收入/结余）+ **日期波浪进度条（30天循环）** |
| 05b | 首页 · 我的日常（深色） | [05b_首页_深色.png](./05b_首页_深色.png) | [05b_home_dark.html](./src/05b_home_dark.html) | 晨雾青瓷暗夜 `#101716`（禁用纯黑）+ 暗色日期波浪进度条与粉彩花盘 |
| 05c | 首页 · 切换至其他事件 | [05c_首页_事件视角.png](./05c_首页_事件视角.png) | [05c_home_event_view.html](./src/05c_home_event_view.html) | 顶栏直切 `南京周末游 ⌄`（无刻意视角提示条）+ **事件日期波浪进度（第 2/3 天）** + 精选影像横排 |
| 05d | 记账入口 · 长按快捷模板 | [05d_记账入口_长按模板.png](./05d_记账入口_长按模板.png) | [05d_quick_record_fab_menu.html](./src/05d_quick_record_fab_menu.html) | M3E `FloatingActionButtonMenu` + `Cookie8Sided` 形变关闭钮 + 3 模板一键入账 |
| 06 | 账目 | [06_账目.png](./06_账目.png) | [06_ledger.html](./src/06_ledger.html) | 任意历史月份切换 + `全部\|支出\|收入\|转账` 筛选 + 搜索/批量归集按钮 |
| 07 | 统计 | [07_统计.png](./07_统计.png) | [07_stats.html](./src/07_stats.html) | `月\|年` 切换 + 近 6 个月柱状趋势图 + `按分类\|按事件` 总额守恒双维度 |
| 08a | 回忆 · 按事件（叠卡） | [08a_回忆.png](./08a_回忆.png) | [08a_memories.html](./src/08a_memories.html) | Apple Wallet / NFC 卡包式纵向叠卡 + 首张事件票根缩略图预览 |
| 08b | 回忆 · 按时间线（单张全图画幅） | [08b_回忆_时间线.png](./08b_回忆_时间线.png) | [08b_memories_timeline.html](./src/08b_memories_timeline.html) | 单张全图 `32dp` 画幅卡（无侧卡干扰）+ 卡内叠层故事与磨砂拖拽日期标尺切换 + `隐藏金额` |
| 08 | 事件详情 | [08_事件详情.png](./08_事件详情.png) | [08_event_detail.html](./src/08_event_detail.html) | 票根总览 + **事件日期波浪进度（7/7天）** + `回忆\|账目\|统计` 三视图切换 + 影像网格 |
| 09 | 记一笔 | [09_记一笔.png](./09_记一笔.png) | [09_add_record.html](./src/09_add_record.html) | `支出\|收入\|转账` + 高频快捷模板胶囊 + 实心选中花盘 + 影像附件入口 + 键盘 |
| 10 | 个人与账户 | [10_个人与账户.png](./10_个人与账户.png) | [10_profile_accounts.html](./src/10_profile_accounts.html) | 净资产小眼睛遮罩 + `仅记流水` 账户标识 + `隐私与安全锁 / 备份与导出 / 主题与外观` |
| 11 | 主题与外观 | [11_主题与外观.png](./11_主题与外观.png) | [11_theme_settings.html](./src/11_theme_settings.html) | 6 套精选 HCT 主题花盘色卡 + 色相滑块自定义主题色 + Android 12+ 动态取色 |
| D01 | 弹窗 · 删除确认 | [D01_删除确认.png](./D01_删除确认.png) | [d01_delete_confirm.html](./src/d01_delete_confirm.html) | 64dp 警示花盘 + 待删记录预览卡 + 取消/删除按钮 |
| D02 | 底部抽屉 · 添加/编辑账户 | [D02_添加账户.png](./D02_添加账户.png) | [d02_add_account.html](./src/d02_add_account.html) | M3E 底部抽屉（支持新增与编辑）：3 大类（银行卡/信用卡/其他支付方式）+ 同位置统一 M3E 染色官方矢量 Icon（8 大银行 / 微信支付 / 支付宝 / 现金 / 自定义）+ 备注/尾号与余额 |
| D03 | 底部面板 · 选择事件 | [D03_选择事件.png](./D03_选择事件.png) | [d03_select_event.html](./src/d03_select_event.html) | 记账归属事件选择面板 + `+ 新建事件` |

---

## 2. 色彩规范：晨雾青瓷（Nordic Teal · HCT 70/20/10）

```kotlin
val CentloreLightColors = lightColorScheme(
    surface = Color(0xFFF4F8F7),
    surfaceContainerLow = Color(0xFFEBF1EF),
    surfaceContainer = Color(0xFFE1EAE7),
    surfaceContainerHigh = Color(0xFFD6E2DF),
    onSurface = Color(0xFF141E1D),
    onSurfaceVariant = Color(0xFF586664),
    outlineVariant = Color(0xFFCBD8D5),
    primary = Color(0xFF0E6E67),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBEBE6),
    onPrimaryContainer = Color(0xFF052E2B),
)

val CentloreDarkColors = darkColorScheme(
    surface = Color(0xFF101716), // 严禁 #000000 纯黑
    surfaceContainerLow = Color(0xFF17201F),
    surfaceContainer = Color(0xFF1E2928),
    surfaceContainerHigh = Color(0xFF263332),
    onSurface = Color(0xFFE7F0EE),
    onSurfaceVariant = Color(0xFF9EB0AD),
    outlineVariant = Color(0xFF31403E),
    primary = Color(0xFF8AD5CE),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF1B423F),
    onPrimaryContainer = Color(0xFFCBEBE6),
)
```

### 多套精选 HCT 主题色板 & 自定义主题色（默认展示：晨雾青瓷）

| 主题名称 | 定位 | 浅色 `surface` / `primaryContainer` / `primary` | 深色 `surface` / `primaryContainer` / `primary` |
| :--- | :--- | :--- | :--- |
| **晨雾青瓷（默认推荐）** | 清爽克制、最搭粉彩花盘 | `#F4F8F7` / `#CBEBE6` / `#0E6E67` | `#101716` / `#1B423F` / `#8AD5CE` |
| **暖阳陶土** | 温暖、有生命力 | `#FAF6F1` / `#FFE0CE` / `#D64B27` | `#171311` / `#492318` / `#FFB499` |
| **海盐钴蓝** | 理性、清透专业 | `#F5F8FC` / `#D6E4FF` / `#1D5BD6` | `#10141B` / `#1C345E` / `#A8C8FF` |
| **林间青柚** | 自然松弛、活力 | `#F6F8F3` / `#C9F0B6` / `#3A6B2C` | `#121611` / `#254B1B` / `#A6D993` |
| **无花果梅** | 艺术感、情绪精致 | `#FCF7F9` / `#FFD9E7` / `#A62B66` | `#181215` / `#571C3B` / `#FFB0D0` |
| **琥珀暖金** | 柔和复古、温润 | `#FBF8F1` / `#FFE6BA` / `#B36B00` | `#17140E` / `#4B3510` / `#FFCC7A` |
| **自定义主题色** | 任意 Seed Color | 通过 Material Color Utilities (`SchemeTonalSpot(Hct.fromInt(seed), isDark, 0.0)`) 自动派生全套 70/20/10 HCT 色阶 | 同左（自动禁用纯黑并降饱和提明度） |
| **跟随系统动态取色** | Android 12+ | `dynamicLightColorScheme(context)` | `dynamicDarkColorScheme(context)` |

### 语义粉彩花盘色表（`FlowerDiscIcon`）

| 语义场景 | 浅色花盘底色 / 图标色 | 深色花盘底色 / 图标色 |
| :--- | :--- | :--- |
| 餐饮 / 咖啡 | `#FFE2CF` / `#C44D25` | `#46281E` / `#FFB499` |
| 交通 / 旅行 / 支付宝 | `#D8EAFF` / `#1E5EB5` | `#1E344D` / `#A6CBFF` |
| 轻食 / 娱乐 / 微信支付 | `#DAF2D6` / `#2F6E2A` | `#223B22` / `#A8DC9E` |
| 购物 / 组装电脑 / 现金 | `#FDEBC8` / `#9A5B06` | `#42341A` / `#F5CC7A` |
| 健身 / 医疗 / 储蓄卡 | `#FFE0D4` / `#C44B27` | `#46281E` / `#FFB499` |
| 选中激活态（记一笔） | `#0E6E67` / `#FFFFFF` | `#8AD5CE` / `#003733` |

---

## 3. 过渡动画与弹簧交互规范（`MotionScheme.expressive()`）

全应用根主题统一启用 `MaterialExpressiveTheme(motionScheme = MotionScheme.expressive())`：

1. **欢迎页 → 引导步骤 1（有机流体形变共享元素）**：
   - 点击「开始记录」时，欢迎页中心的 `OrganicBlobShape` 通过 `androidx.graphics.shapes.Morph(OrganicBlob, Cookie8Sided)` 平滑收缩并位移至「02 个人资料」页的 `132dp` 花盘头像位置（`defaultSpatialSpec()`），文字与底部按钮执行 `fastEffectsSpec()` 淡出/滑入。
2. **引导 3 步间切换（进度条弹性伸展 + 内容水平位移）**：
   - 顶部 3 段进度条采用 `animateDpAsState`（`32dp ↔ 44dp`）配合弹簧超调；页面主体做 `32dp` 轻量水平位移 + 透明度交叉过渡，严禁生硬切屏。
3. **底部悬浮栏（`HorizontalFloatingToolbar`）与 `+` 记账入口（轻点 + 长按双交互）**：
   - 切换 `首页 / 账目 / 统计 / 回忆` 时，选中项胶囊按 `flex: 1 ↔ 1.45` 弹性挤压展开，文字标签做 `fadeIn + expandHorizontally`；
   - **轻点**右侧 `60dp` 超椭圆 `+` FAB，通过容器变换展开为「09 记一笔」全屏面板；
   - **长按** `+` FAB 时，按钮通过 `Morph` 形变为 `Cookie8Sided` 8 瓣花盘关闭钮（`×`），同时向上弹簧展开官方 **`FloatingActionButtonMenu`** 高频模板胶囊（`05d_记账入口_长按模板.png`），轻触任意模板一键入账并弹出 3 秒 `[撤销]` 提示。
4. **花盘图标轻转反馈（`FlowerDiscIcon`）**：
   - 点击任意记账分类或列表行花盘时，底盘 `Cookie8Sided` 沿中心做 `0° → 24°` 弹簧轻转并微幅缩放（`scale 0.94 → 1.06`），内部图标保持水平不旋转，赋予极佳物理触感。
5. **回忆双视图动效（Apple Wallet 叠卡 + 日期标尺全图切换）**：
   - **按事件（`08a_回忆.png`）**：点击卡包中的任意事件卡，卡片平滑抽出并结合封面 `SharedTransitionLayout` 展开进入 `08_事件详情`；
   - **按时间线（`08b_回忆_时间线.png`）**：中间单张 `32dp` 全图画幅卡随底部磨砂日期标尺的拖拽实时切换（图像交叉淡入 + 轻微视差位移，支持震动刻度反馈 `HapticFeedbackType.TextHandleMove`）；开启「隐藏金额」时金额平滑淡出，秒变纯净相册。
6. **日期波浪进度条（`LinearWavyProgressIndicator` · 时光进度）**：
   - 不与预算挂钩，纯按 **日期进度** 驱动：阶段性事件（有起止日期）按 `已过天数 / 总天数` 推进（如 `2/3 天`、`7/7 天`）；常驻/永久事件（如「我的日常」）及全局本月视角按 **30 天一循环**（`第 X / 30 天`）流动推进，进入页面时由 `0f → progress` 弹簧展开，退到后台时振幅平滑归零。

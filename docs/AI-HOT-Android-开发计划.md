# AI HOT Android 开发计划

## 1. 目标与输入依据

本计划用于指导 AI HOT Android 客户端从文档阶段进入工程实现阶段。当前仓库尚未包含 Android 工程骨架，因此开发从创建 Gradle Android 项目、`app` module 和基础包结构开始。

输入依据：

- `docs/需求文档/产品功能需求草案.md`
- `docs/需求文档/技术选型建议.md`
- `docs/接口文档/openapi.yaml`
- `docs/原型图/AI HOT.html`
- `docs/原型图/screens.jsx`
- `docs/原型图/components.jsx`
- `docs/原型图/data.jsx`

交付目标：

- 建立单 Activity + Jetpack Compose 的 Android 客户端。
- 完成日报、精选、关注、我的 4 个底部 Tab。
- 接入 AI HOT 匿名只读公开 API。
- 支持本地缓存、离线展示、收藏、订阅词、设置项和后续本地通知扩展。
- 原型图中的关键页面状态都能在真实 App 中复现。

非目标：

- 不做账号体系、云同步、服务端推送和用户写接口。
- 不做正文抓取式阅读模式，详情页使用 WebView 打开来源原文。
- 不自研网络层、分页框架、图片缓存、后台任务调度或导航框架。
- P0 不拆多 Gradle module，先在单 `app` module 内按 package 分层。

## 2. 成功标准

P0 完成时应满足：

- App 可编译、可安装、可打开。
- 底部导航包含「日报」「精选」「关注」「我的」。
- 「日报」能请求最新日报，支持加载、空态、错误、昨日回落和下拉刷新。
- 「精选」能按分类展示服务端精选内容，支持搜索和分页加载。
- 「我的」能设置深色模式、字体大小、清除缓存、查看关于页。
- 点击日报或精选条目能进入 WebView 详情页。
- Ktor 请求统一带浏览器 User-Agent。
- Room 能缓存日报、资讯列表和收藏数据。
- DataStore 能保存设置项和订阅词。
- 单元测试覆盖 API 解析、缓存策略、Repository 状态转换和分页 key。

P1 完成时应满足：

- 日报存档 / AI 日历可通过顶栏日历图标进入。
- 收藏入口在「我的」中可用，收藏内容离线可看。
- 关注 Tab 可管理关键词订阅，并按关键词聚合关注流。
- 搜索历史和 24h / 3 天 / 7 天时间窗筛选可用。
- 通知设置入口可保存用户开关和提醒时间。

P2 完成时应满足：

- WorkManager 每日轮询能在新日报生成后触发本地通知。
- 单条资讯分享图和今日简报长图可生成并调用系统分享。
- Jetpack Glance 桌面 Widget 可展示今日头条或主编导语。
- 骨架屏、Edge-to-edge、动态取色和必要转场打磨完成。

## 3. 总体架构

技术栈：

| 领域 | 方案 |
|---|---|
| UI | Jetpack Compose、Material 3、Material Icons |
| 导航 | Navigation Compose |
| 状态管理 | ViewModel、StateFlow、Lifecycle Compose |
| 网络 | Ktor Client、kotlinx.serialization |
| 分页 | Paging 3、paging-compose、RemoteMediator |
| 数据库 | Room、room-ktx、room-paging |
| 偏好设置 | DataStore Preferences |
| 图片 | Coil 3、coil-compose、网络 fetcher |
| 后台任务 | WorkManager、CoroutineWorker |
| 详情页 | WebView + Compose AndroidView |
| 分享 | Compose 渲染 Bitmap、FileProvider、Android Sharesheet |
| Widget | Jetpack Glance |
| 依赖注入 | Hilt、hilt-navigation-compose、hilt-work |
| 测试 | JUnit、kotlinx-coroutines-test、Ktor MockEngine、Room in-memory、Compose UI Test、WorkManager Test |

建议包结构：

```text
app/src/main/java/com/aihot/app
├── MainActivity.kt
├── AiHotApp.kt
├── navigation
│   ├── AiHotNavHost.kt
│   ├── AiHotRoute.kt
│   └── BottomNavItem.kt
├── core
│   ├── model
│   ├── network
│   ├── database
│   ├── datastore
│   ├── repository
│   ├── designsystem
│   └── util
├── feature
│   ├── daily
│   ├── selected
│   ├── follow
│   ├── mine
│   ├── detail
│   └── archive
├── worker
├── sharing
└── widget
```

架构原则：

- Composable 只消费 UI state 和事件回调，不直接访问 API、Room 或 DataStore。
- ViewModel 负责触发业务动作、合并 Repository 结果、暴露 StateFlow。
- Repository 负责远端数据、本地缓存和领域模型转换。
- 网络 DTO、Room Entity、UI Model 分开定义，避免公开 API shape 变化直接影响 UI。
- P0 保持单 module，后续只有当 Widget、分享、后台任务明显扩大边界时再评估拆 module。

## 4. API 与数据模型

### 4.1 网络接口

定义 `AiHotApi`：

```kotlin
interface AiHotApi {
    suspend fun getLatestDaily(): DailyReportDto
    suspend fun getDaily(date: LocalDate): DailyReportDto
    suspend fun getDailies(take: Int): DailyEntriesDto
    suspend fun getItems(query: ItemQuery, etag: String? = null): ItemListResponse
}
```

`ItemQuery` 字段：

- `mode`: `selected` 或 `all`，默认 `selected`。
- `category`: `ai-models`、`ai-products`、`industry`、`paper`、`tip` 或空。
- `since`: 最近 7 天内的 ISO datetime。
- `take`: 默认 50，最大 100。
- `cursor`: 上次响应的 `nextCursor`，原样回传。
- `q`: 搜索词，至少 2 个字符才发起服务端搜索。

网络约束：

- `/api/public/*` 必须统一注入浏览器 User-Agent。
- `items` 分页请求串行执行，翻页间隔约 200ms。
- 识别 429 和实际可能出现的 503，退避 1 到 2 秒后重试。
- `/api/public/items` 支持 ETag，按 query hash 存 `lastEtag`，请求时带 `If-None-Match`。
- `/api/public/daily` 早晨未生成时可能返回 404，日报页回落到昨日日报并提示。
- `items.since` 只能表达最近 7 天，更早历史统一走 `/api/public/dailies` 和 `/api/public/daily/{date}`。

### 4.2 领域模型

定义 UI 可复用的条目模型：

```kotlin
data class AiHotEntry(
    val entryKey: String,
    val itemId: String?,
    val url: String,
    val title: String,
    val summary: String?,
    val sourceName: String,
    val publishedAt: Instant?,
    val category: AiHotCategory?,
    val origin: EntryOrigin,
)
```

关键规则：

- `/items` 返回稳定 `id`，`entryKey` 使用 `item:<id>`。
- `/daily.sections[].items` 没有远端 id，`entryKey` 使用 `daily:<date>:<sourceUrl hash 或 title hash>`。
- 日报条目和精选条目最终都转换成 `AiHotEntry`，以便复用卡片、详情和收藏逻辑。
- `category` 只使用公开 API 中的 5 个分类，不自行扩展隐藏分类。

### 4.3 Room 表

建议实体：

- `DailyEntity`: `date`、`generatedAt`、`windowStart`、`windowEnd`、`leadTitle`、`leadParagraph`、`updatedAt`。
- `DailySectionEntity`: `date`、`sectionIndex`、`label`。
- `DailyEntryEntity`: `entryKey`、`date`、`sectionLabel`、`title`、`summary`、`sourceName`、`sourceUrl`。
- `FeedItemEntity`: `id`、`title`、`url`、`source`、`publishedAt`、`summary`、`category`、`queryKey`、`sortIndex`、`cachedAt`。
- `FavoriteEntity`: `entryKey`、`itemId`、`url`、`title`、`summary`、`sourceName`、`category`、`createdAt`。
- `CacheMetaEntity`: `queryKey`、`endpoint`、`etag`、`nextCursor`、`updatedAt`。
- `NotificationMetaEntity`: `kind`、`lastNotifiedKey`、`lastNotifiedAt`。

缓存规则：

- 日报成功请求后写入 Room；404 回落时读取昨日缓存或请求昨日接口。
- 精选列表使用 Room-backed `Pager` + `RemoteMediator`。
- 每个 `mode + category + q + since + take` 组合生成独立 `queryKey`。
- 304 响应不解析 body，直接复用本地缓存。
- 清除缓存删除日报缓存、精选缓存、CacheMeta 和 Coil 缓存，不删除收藏、订阅词和用户设置。

### 4.4 DataStore 设置

Preferences DataStore 字段：

- `appearance`: `system`、`light`、`dark`。
- `fontScale`: `90`、`100`、`112`、`125`。
- `dailyNotificationEnabled`: Boolean。
- `dailyNotificationHour`: 默认 8。
- `followKeywords`: 字符串集合或 JSON 字符串。
- `searchHistory`: 最近搜索词列表，最多保存 10 个。

## 5. 里程碑计划

### 5.1 P0 项目骨架与基础能力

目标：让 App 能跑起来，并完成日报、精选、我的、详情页主流程。

#### P0-1 创建 Android 工程

开发任务：

- 创建 `settings.gradle.kts`、根 `build.gradle.kts`、`gradle/libs.versions.toml` 和 `app/build.gradle.kts`。
- 配置 Kotlin、Android Application、Compose、KSP、Hilt。
- 创建 `MainActivity`，启用 Compose、Edge-to-edge 和 Material 3 Theme。
- 设置 applicationId、minSdk、targetSdk、namespace。

验收：

- `./gradlew :app:assembleDebug` 成功。
- App 启动后显示底部 4 Tab 空壳页面。

#### P0-2 设计系统与导航

开发任务：

- 建立 `AiHotTheme`，接入 Material 3 colorScheme、Typography 和字体缩放。
- 实现底部导航：日报、精选、关注、我的。
- 定义路由：`DailyRoute`、`SelectedRoute`、`FollowRoute`、`MineRoute`、`DetailRoute`、`ArchiveRoute`、`FavoritesRoute`、`AboutRoute`。
- 抽取通用组件：`AiHotTopAppBar`、`AiHotNewsCard`、`AiHotStateView`、`AiHotFilterChip`、`AiHotBottomSheet`。

验收：

- 四个 Tab 可切换并保持基础返回栈。
- 页面不直接依赖原型 HTML，使用 Compose 原生组件实现。
- 深色模式跟随系统时，基础色彩可正常切换。

#### P0-3 网络层

开发任务：

- 建立 Ktor Client，统一 base URL `https://aihot.virxact.com`。
- 统一添加浏览器 User-Agent、`Accept: application/json`。
- 接入 kotlinx.serialization DTO。
- 将 304、400、404、429、503 映射成领域错误。
- 为 429/503 配置 1 到 2 秒退避重试。
- 用 Ktor MockEngine 编写 API 单元测试。

验收：

- Mock 测试确认请求头包含浏览器 User-Agent。
- Mock 测试确认 `items` query 参数正确编码。
- Mock 测试确认 304 不尝试解析 JSON body。
- Mock 测试确认 404 可映射为日报未生成状态。

#### P0-4 Room、DataStore 与 Repository

开发任务：

- 创建 Room database、DAO 和实体。
- 创建 DataStore 管理外观、字体、通知、搜索历史和订阅词。
- 实现 `DailyRepository`、`SelectedRepository`、`SettingsRepository`、`FavoriteRepository`。
- 实现 DTO 到 Entity、Entity 到 `AiHotEntry` 的 mapper。
- 实现清除缓存逻辑，保护收藏和设置不被删除。

验收：

- Room in-memory 测试覆盖日报写入和读取。
- 测试日报条目无远端 id 时能生成稳定 `entryKey`。
- 测试收藏写入后离线可读。
- 测试清除缓存不删除 `FavoriteEntity` 和 DataStore 设置。

#### P0-5 日报 Tab

开发任务：

- 实现日报 ViewModel 状态：`Loading`、`Content`、`Fallback`、`Empty`、`Error`。
- 请求 `/api/public/daily`，渲染 5 个版块卡片：模型、产品、行业动态、论文研究、技巧与观点。
- 404 时请求或读取昨日日报，展示昨日回落提示。
- 实现下拉刷新。
- 点击条目进入详情页。

验收：

- 加载中展示 Skeleton。
- 空态展示刷新按钮。
- 错误态展示重试按钮。
- 昨日回落状态有明确提示。
- 下拉刷新能重新触发请求并更新缓存。

#### P0-6 精选 Tab

开发任务：

- 实现顶部搜索框，点击进入搜索模式。
- 实现分类 chip：全部、模型、产品、行业、论文、技巧。
- 分类映射到 `category`: 空、`ai-models`、`ai-products`、`industry`、`paper`、`tip`。
- 使用 Paging 3 加载 `/api/public/items?mode=selected`。
- 支持 `nextCursor` 原样回传。
- 搜索词不少于 2 个字符时请求 `q`。
- 搜索词不足 2 个字符时展示历史搜索。

验收：

- 分类切换会重建 query key 并刷新列表。
- 翻页到底后按 `hasNext=false` 停止。
- 搜索不足 2 个字符不发网络请求。
- 搜索结果为空时展示空态。
- Paging LoadState 能驱动底部加载、错误和重试。

#### P0-7 我的 Tab

开发任务：

- 实现外观设置：跟随系统、浅色、深色。
- 实现字体大小 BottomSheet：小、正常、大、超大。
- 实现清除缓存 AlertDialog。
- 实现关于页。
- 显示收藏入口占位和通知设置入口，P0 可显示但不强制完成业务功能。

验收：

- 外观设置保存后重启仍生效。
- 字体大小影响日报、精选、关注、详情页主要文本。
- 清除缓存确认后缓存大小归零或重新计算。
- 关于页展示 AI HOT 名称、版本和简介。

#### P0-8 WebView 详情页

开发任务：

- 使用 `AndroidView` 承载 WebView。
- 顶部显示返回按钮、域名和加载进度条。
- 失败态展示重试和浏览器打开按钮。
- 底部操作栏包含收藏、分享、浏览器打开、复制链接。
- P0 的分享按钮可先调用系统分享文本链接，P2 再升级为图片分享。

验收：

- 点击条目能打开对应 url。
- 页面加载失败时可重试。
- 复制链接写入剪贴板。
- 浏览器打开使用系统 Intent。
- 收藏状态能在详情页和列表卡片同步。

### 5.2 P1 核心增强

目标：补齐需求中的核心增强，让本地个性化能力可用。

#### P1-1 日报存档 / AI 日历

开发任务：

- 日报页顶栏日历图标进入 `ArchiveRoute`。
- 请求 `/api/public/dailies?take=30`，展示 `date` 和 `leadTitle`。
- 日历按月份展示有日报的日期。
- 点击有日报日期后请求 `/api/public/daily/{YYYY-MM-DD}`。
- 无日报月份展示空态。

验收：

- 日历仅允许点击有日报日期。
- 存档列表展示总期数、日期、leadTitle 和版块信息。
- 日期日报加载后复用日报版块 UI。
- 404 时展示该日无日报状态。

#### P1-2 收藏

开发任务：

- 列表卡片和详情页收藏按钮写入 `FavoriteEntity`。
- 「我的收藏」页面读取收藏列表。
- 支持取消收藏。
- 收藏数据保留标题、摘要、来源和 url，保证离线可看。

验收：

- 日报条目和精选条目都可收藏。
- 同一 url 或同一 `entryKey` 不重复收藏。
- 取消收藏后列表和详情状态同步。
- 清除缓存后收藏仍存在。

#### P1-3 关注 Tab

开发任务：

- DataStore 管理订阅词。
- 空订阅时展示引导添加关键词。
- 添加关键词 BottomSheet 支持输入和推荐词。
- 推荐词包含 OpenAI、Gemini、RAG、Sora、大模型、AI Agent。
- 对每个订阅词串行请求 `items?q=<keyword>`。
- 合并结果后按 `id` 去重，并按 `publishedAt` 倒序展示。

验收：

- 添加重复关键词不会产生重复订阅。
- 删除关键词后关注流即时刷新。
- 多关键词命中同一条资讯时只展示一次。
- 关注流卡片显示命中的关键词 chip。
- 无命中结果时展示空态。

#### P1-4 搜索增强

开发任务：

- 保存最近 10 个搜索词。
- 支持清除搜索历史。
- 实现时间窗 chip：24h、3 天、7 天。
- 时间窗映射为最近 7 天内的 `since`。

验收：

- 点击历史搜索会填入搜索框并触发搜索。
- 少于 2 个字符不会写入历史。
- 时间窗切换会刷新查询。
- 超出 7 天的窗口不会出现在 UI 中。

#### P1-5 通知设置入口

开发任务：

- 「我的」中实现每日日报推送开关和提醒时间。
- 保存到 DataStore。
- Android 13+ 在启用通知时申请通知权限。
- 具体轮询任务在 P2 接入。

验收：

- 通知开关和提醒时间重启后保持。
- 未授权通知权限时有清晰提示。
- 关闭开关后不会调度日报 Worker。

### 5.3 P2 亮点能力

目标：增强传播、触达和体验质感。

#### P2-1 WorkManager 每日日报提醒

开发任务：

- 创建 `DailyNotificationWorker`。
- Worker 读取通知开关和提醒时间。
- 请求 `/api/public/daily`。
- 若接口提供 ETag，则用 `If-None-Match` 和 304 判断无更新。
- 若日报接口无 ETag，则比较 `date/generatedAt` 和 `NotificationMetaEntity`。
- 有新日报时发本地通知，点击进入日报页或对应日期页。

验收：

- 304 时不发通知。
- 同一日报不会重复通知。
- 404 时不发通知并等待下次调度。
- 关闭通知开关会取消已调度任务。
- WorkManager Test 能覆盖新日报、无更新、404、关闭开关四类场景。

#### P2-2 分享图与长图

开发任务：

- 创建分享卡片 Compose 组件，展示标题、摘要、来源、品牌和日期。
- 将 Compose 渲染为 Bitmap。
- 通过 FileProvider 暴露临时图片 URI。
- 单条资讯底部分享按钮生成资讯分享图。
- 日报页新增今日简报长图入口。

验收：

- 分享图在浅色和深色主题下文字清晰。
- 长标题和长摘要不会溢出。
- 系统分享面板能收到图片 URI。
- 临时文件可定期清理。

#### P2-3 Jetpack Glance Widget

开发任务：

- 创建 Glance Widget。
- 展示今日头条或日报主编导语。
- 点击 Widget 打开 App 日报页。
- Widget 数据来自 Room 缓存。
- App 更新日报缓存后触发 Widget 刷新。

验收：

- 桌面可添加 Widget。
- 无缓存时展示简洁空态。
- 有缓存时展示标题和日期。
- 点击能进入 App。

#### P2-4 体验打磨

开发任务：

- 列表和日报页加入 Shimmer 骨架屏。
- 全 App 启用 Edge-to-edge。
- 支持 Material You 动态取色。
- 卡片到详情页增加必要转场。
- 统一 Snackbar、错误态、空态和重试按钮样式。

验收：

- 常见页面在浅色、深色、动态取色下均可读。
- 骨架屏不造成布局跳动。
- 错误态和空态文案与原型一致或含义一致。

## 6. 原型状态覆盖清单

日报页：

- 正常内容：日期标签、5 个日报版块、版块内 2 到 3 条资讯。
- 加载中：`SkeletonDigest`。
- 昨日回落：`FallbackBanner`。
- 空态：今天还没有新资讯。
- 错误：重试按钮。
- 下拉刷新：顶部刷新指示器。

精选页：

- 浏览模式：搜索框、分类 chip、列表、底部加载更多。
- 搜索模式：返回、输入框、清除按钮。
- 历史搜索：历史 chip、清除历史。
- 搜索结果：结果数量、时间窗筛选、资讯列表。
- 无结果：搜索空态。

关注页：

- 无订阅词：引导添加关键词。
- 有订阅词：订阅词 chip、折叠管理、关注流。
- 添加关键词：BottomSheet、输入框、推荐关键词、重复关键词禁用。

我的页：

- 外观分组：深色模式 segmented buttons。
- 字体大小：BottomSheet。
- 内容分组：我的收藏。
- 通知推送：每日日报推送入口。
- 通用分组：清除缓存、关于我们。
- 清除缓存：AlertDialog。

详情页：

- WebView 顶栏：返回、域名、加载进度。
- 正常加载：网页内容区域。
- 加载失败：重试、浏览器打开。
- 底部操作：收藏、分享、浏览器、复制。
- Snackbar：收藏、分享、复制反馈。

日报存档 / AI 日历：

- 月份切换。
- 有日报日期可点。
- 无日报月份空态。
- 历史日报列表。
- 点击历史日报打开对应日报。

## 7. 测试策略

单元测试：

- Ktor MockEngine 覆盖请求头、query 参数、304、404、429、503。
- Mapper 测试覆盖 `DailyReportDto`、`ItemDto` 到 `AiHotEntry`。
- Repository 测试覆盖日报回落、缓存读取、收藏、清除缓存。
- DataStore 测试覆盖外观、字体、订阅词、搜索历史、通知设置。
- Paging 测试覆盖 `nextCursor`、`hasNext=false`、分类切换和搜索 query key。

数据库测试：

- Room in-memory 测试实体写入、查询、删除缓存、收藏保留。
- `entryKey` 稳定性测试，保证同一日报条目不会重复收藏。

UI 测试：

- Compose UI Test 覆盖底部导航切换。
- 日报页加载、空态、错误、昨日回落状态。
- 精选搜索和分类 chip。
- 添加关键词 BottomSheet。
- 字体大小 BottomSheet。
- 清除缓存 Dialog。
- WebView 详情失败态。

集成验证：

- `./gradlew :app:testDebugUnitTest`
- `./gradlew :app:connectedDebugAndroidTest`
- `./gradlew :app:assembleDebug`
- 在 Android 13+ 设备验证通知权限。
- 在无网络或弱网环境验证缓存回显。

## 8. 推荐执行顺序

1. 创建 Android 工程骨架和依赖版本管理。
2. 完成主题、导航和空壳页面。
3. 完成网络 DTO、Ktor Client 和 Mock 测试。
4. 完成 Room、DataStore、Repository 和 mapper。
5. 开发日报 Tab，并验证 404 昨日回落。
6. 开发精选 Tab，并接入 Paging 3。
7. 开发我的 Tab 和基础设置。
8. 开发 WebView 详情页。
9. 补充 P0 自动化测试和手工验收。
10. 进入 P1：存档日历、收藏、关注、搜索增强、通知设置。
11. 进入 P2：WorkManager、分享图、Glance Widget、体验打磨。

## 9. 风险与默认取舍

- 当前 API 匿名只读，所有个性化能力必须本地优先，不能设计需要服务端保存的功能。
- `/api/public/items` 的 `source` 是字符串，不要和旧接口的 source 对象混用。
- `/daily.sections[].items` 与 `/items` shape 不完全一致，不能假设二者都有远端 id。
- 搜索接口 `q` 只保证标题和摘要匹配，不承诺信源筛选能力。
- WorkManager 适合每日早晨的最终执行，不适合精确到秒的闹钟。
- WebView 是唯一需要桥接 View 的页面，其他页面都使用 Compose 原生实现。
- Coil 在 P0 不一定有稳定远程缩略图字段可用，但依赖可保留给后续图片能力和分享图预览。
- P0 单 module 更利于快速交付；多 module 拆分作为后续工程治理事项，不作为首轮前置工作。

## 10. 文档自检命令

生成或修改本计划后，运行：

```bash
rg -n 'TO''DO|TB''D|待''定' docs/AI-HOT-Android-开发计划.md
rg -n "Jetpack Compose|Navigation Compose|Material 3|Ktor|Room|DataStore|WorkManager|Paging 3|WebView|Glance" docs/AI-HOT-Android-开发计划.md
```

第一条命令应无输出。第二条命令应能命中核心技术栈。

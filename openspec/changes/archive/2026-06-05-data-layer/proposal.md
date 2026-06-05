## Why

P0-3 已把网络层（Ktor Client、四端点 `AiHotApi`、DTO、304/错误语义）铺好，但拿到的还只是**易变的传输层 shape**：DTO 时间是字符串、`category` 是 slug、`/items` 与 `/daily.sections[].items` 不同构（后者**没有远端 id**）、304 只表达「未变更」却没有可复用的本地缓存。本变更落地开发计划 P0-4：把网络结果**解析为统一领域模型 `AiHotEntry`、落地 Room 缓存与 DataStore 偏好、由 Repository 收口数据编排**，让上层各 Tab（P0-5 起）只面对稳定的领域模型与「缓存优先回显」的数据流，而不必各自重复处理 API 的非直觉约束。

## What Changes

- **领域模型落地**：定义 UI 可复用的 `AiHotEntry`、5 个分类的 `AiHotCategory` 枚举、`EntryOrigin`（区分日报条目 / 精选条目来源）；日报条目与精选条目最终都归一为 `AiHotEntry`，以复用卡片、详情、收藏逻辑。
- **三层 mapper**：实现 DTO → Entity、Entity → `AiHotEntry` 的转换；在此层把 ISO 字符串解析为领域时间（kotlinx-datetime，容错失败返回 `null`）、把 `category` slug 映射为 `AiHotCategory`；为**无远端 id 的日报条目**派生稳定的 `entryKey`（`daily:<date>:<sourceUrl 或 title 的哈希>`），`/items` 条目用 `item:<id>`。
- **Room 缓存层**：建立 `AiHotDatabase`、实体（`DailyEntity`/`DailySectionEntity`/`DailyEntryEntity`/`FeedItemEntity`/`FavoriteEntity`/`CacheMetaEntity`）与对应 DAO；精选按 `queryKey`（`mode+category+q+since+take` 组合）分桶缓存并保留 `sortIndex` 顺序；`CacheMetaEntity` 按 `queryKey` 持久化 ETag 与 `nextCursor`，承接网络层的 304 条件请求。
- **DataStore 偏好层**：建立 Preferences DataStore，管理 `appearance`/`fontScale`/`dailyNotificationEnabled`/`dailyNotificationHour`/`followKeywords`/`searchHistory`（订阅词与搜索历史以 JSON 编码保序，搜索历史去重并上限 10）。
- **四个 Repository**：`DailyRepository`（含 `/daily` 404 时回落昨日缓存 / 请求昨日日报的**数据编排**，并标记回落态）、`SelectedRepository`（按 `queryKey` 写读精选缓存、承接 ETag/304 复用本地）、`FavoriteRepository`（按 `entryKey`/url 去重收藏、离线可读）、`SettingsRepository`（包装 DataStore，暴露 `Flow` 与写入）。
- **清除缓存语义**：实现只清日报缓存、精选缓存、`CacheMetaEntity` 的清缓存逻辑，**不删除** `FavoriteEntity`、订阅词与用户设置。
- **依赖注入**：用 Hilt 提供 `AiHotDatabase` 各 DAO、`DataStore<Preferences>` 与四个 Repository 单例。
- **构建与依赖**：在 Version Catalog 新增 Room（runtime/ktx/compiler-KSP）、DataStore Preferences，以及测试用 Robolectric、`androidx.test:core`；Room 用 **KSP**（不用 KAPT）。
- **单元测试**：用 Robolectric 在 JVM `app/src/test` 覆盖 Room 实体读写、清缓存保留收藏与设置、`entryKey` 稳定性（同一日报条目不重复收藏）、收藏离线可读、mapper 转换、DataStore 偏好读写、日报 404 昨日回落。

## Capabilities

### New Capabilities
- `local-cache`: Room 本地缓存能力——日报（report/section/entry）、精选（按 `queryKey` 分桶 + `sortIndex`）、收藏、缓存元数据（ETag/`nextCursor`）的实体与 DAO，以及「清除缓存只清缓存、不动收藏」的删除语义；作为离线回显与 304 复用的本地权威。
- `user-preferences`: DataStore 用户偏好能力——外观 / 字体缩放 / 日报通知开关与时间 / 订阅词 / 搜索历史的本地持久化读写，搜索历史去重保序且上限 10；清除缓存不影响这些偏好。
- `repository`: 领域层能力——统一领域模型 `AiHotEntry` 与 `AiHotCategory`、三层 mapper（含时间解析、分类映射、日报条目稳定 `entryKey` 派生）、四个 Repository 的数据编排（日报 404 昨日回落、ETag/304 缓存优先、收藏去重、清缓存保护）。

### Modified Capabilities
<!-- 无。本变更消费 P0-3 的 `network` 契约（`AiHotApi`/DTO/`ItemListResponse`/`AiHotApiException`），未改变其需求本身。 -->

## Impact

- **新增文件**：
  - `core/model/`：`AiHotEntry.kt`、`AiHotCategory.kt`、`EntryOrigin.kt`。
  - `core/database/`：`AiHotDatabase.kt`、`entity/`（6 个实体）、`dao/`（`DailyDao`/`FeedItemDao`/`FavoriteDao`/`CacheMetaDao`）、`di/DatabaseModule.kt`。
  - `core/datastore/`：偏好 key 定义、`di/DataStoreModule.kt`。
  - `core/repository/`：四个 Repository 接口与实现、`mapper/`（DTO→Entity、Entity→Model、`entryKey`/分类/时间工具）、`di/RepositoryModule.kt`。
- **新增测试**：`app/src/test/` 下的 Room（Robolectric in-memory）、mapper、Repository、DataStore 单元测试与必要 fixture。
- **依赖**：Version Catalog 新增 `androidx.room:room-runtime`/`room-ktx`/`room-compiler`（KSP）、`androidx.datastore:datastore-preferences`；测试新增 `org.robolectric:robolectric`、`androidx.test:core(-ktx)`。复用既有 `kotlinx-serialization-json`（编码订阅词/搜索历史）与 `kotlinx-datetime`（领域时间）。
- **构建配置**：`app/build.gradle.kts` 新增上述 `implementation` 与 `ksp(room-compiler)`、`testImplementation`；`app/src/test` 配置 Robolectric（`testOptions { unitTests { isIncludeAndroidResources = true } }` 按需）。
- **不在本次范围**（留给后续里程碑，避免越界）：
  - Paging 3 的 `RemoteMediator` / `Pager` 接入与翻页 200ms 串行编排（P0-6 精选 Tab）。
  - `NotificationMetaEntity` 与通知去重（P2 WorkManager）。
  - Coil 磁盘缓存的清除（Coil 图片能力接入后再挂到清缓存流程）。
  - 各 Tab 的 ViewModel / UI 状态机（日报回落提示的**渲染**属 P0-5，本次只在 Repository 产出回落**数据**与标记）。

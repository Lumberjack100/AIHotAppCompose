## Context

P0-3 已交付网络层：Ktor Client（浏览器 UA、JSON 协商、Debug 日志）、四端点 `AiHotApi`、DTO（时间为 `String`、`source` 为 `String`、日报分节条目无远端 id）、`ItemListResponse`（200 携 ETag / 304 `NotModified`）、`AiHotApiException`（400/404/429·503/Network/Unexpected）。本变更落地 P0-4，在网络层之上建立**领域模型 + 本地缓存 + 偏好 + Repository 编排**，让 P0-5 起的各 Tab 只面对稳定的 `AiHotEntry` 与「缓存优先回显」的数据流。

约束来源：

- **AGENTS.md / 开发计划**：单 `app` module 按 package 分层；三层模型分离（DTO / Entity / Model 各自定义，mapper 转换）；单向数据流（Composable→ViewModel→Repository→数据源）；Room 用 **KSP**；YAGNI（只实现当前里程碑所需）；数据层与缓存策略**优先单元测试**覆盖。
- **公开 API 的非直觉约束**（已在网络层收口语义，本层承接缓存/编排）：日报 404 = 当期未生成（回落昨日）；`/items` 支持 ETag，304 复用本地缓存；`/daily.sections[].items` 无远端 id，需派生稳定 `entryKey`；每个 `mode+category+q+since+take` 组合是独立缓存桶。
- **现有工程事实**：`minSdk=26`、`JVM_17`、Hilt+KSP 已就位；`app/src/test`（JVM 单测）与 `app/src/androidTest` 已存在；已有 `kotlinx-serialization-json` 与 `kotlinx-datetime` 依赖可复用。

本层的核心张力：哪些属 P0-4、哪些留给后续里程碑。原则是 **P0-4 只做「领域模型 + 持久化 + Repository 数据编排」，把「Paging 翻页机制 + UI 状态机 + 后台任务 + 图片缓存」留给各自里程碑**。

## Goals / Non-Goals

**Goals:**

- 领域模型 `AiHotEntry` / `AiHotCategory` / `EntryOrigin`，与 DTO/Entity 分离，由 mapper 转换。
- Room `AiHotDatabase`：日报（report/section/entry）、精选（按 `queryKey` 分桶 + `sortIndex`）、收藏、缓存元数据（ETag/`nextCursor`）实体与 DAO。
- DataStore 偏好：外观/字体/通知/订阅词/搜索历史，订阅词与历史保序、历史去重上限 10。
- 四个 Repository：`DailyRepository`（404 昨日回落编排 + 缓存写读）、`SelectedRepository`（ETag/304 缓存优先）、`FavoriteRepository`（去重 + 离线）、`SettingsRepository`（DataStore 包装）。
- 清除缓存：只清缓存表，保护收藏与偏好。
- Hilt 提供数据库/DAO/DataStore/Repository 单例。
- Robolectric JVM 单测覆盖：Room 读写、清缓存边界、`entryKey` 稳定性、收藏离线、mapper 容错、DataStore 读写、日报回落。

**Non-Goals:**

- 不接入 Paging 3 的 `RemoteMediator` / `Pager`，不在本层做翻页 200ms 串行间隔（P0-6 精选 Tab）。`SelectedRepository` 只提供「按 query 取一页 + 写读缓存 + ETag/304」的原子能力，供 P0-6 包装。
- 不实现 `NotificationMetaEntity` 与通知去重（P2 WorkManager）。
- 不清除 Coil 磁盘缓存（Coil 接入后再挂到清缓存编排）。
- 不写任何 ViewModel / UI 状态机；日报回落的**提示渲染**属 P0-5，本层只产出回落**数据 + 标记**。
- 不做数据库 schema 迁移策略（P0 首版无历史库，建库即最新；`fallbackToDestructiveMigration` 足够，见 D9）。

## Decisions

### D1：三层模型严格分离，时间/分类解析下沉到 mapper

- 新增 `core/model`：`AiHotEntry`、`AiHotCategory`（5 分类枚举，带 `apiSlug`）、`EntryOrigin`（`DAILY`/`ITEM`）。Entity 不复用 DTO，Model 不复用 Entity。
- DTO 的时间字符串、`category` slug **在 mapper 阶段**解析为 `Instant` / `AiHotCategory`；解析失败一律降级（时间→`null`、分类→`null`），不抛异常。
- **理由**：AGENTS 硬规则。把解析放 mapper 而非 DTO/Entity，使「API shape 变化」「时区/容错策略」「分类口径」改动都收敛在一处，不回头改传输层或表结构。
- **备选**：在 Entity 里直接存解析后的 `Instant`。**否决**：会让「忠实缓存 API 原值」与「领域解析」纠缠；Entity 存原始字符串 + 派生列（如排序用 `publishedAt`）更直接，解析仍由 Entity→Model mapper 负责。

### D2：`entryKey` 派生——items 用远端 id，日报用 `date + sourceUrl/title` 哈希

- `item:<id>`（`/items` 有稳定 id）；`daily:<date>:<hash>`，`hash` 取 `sourceUrl` 的稳定摘要，`sourceUrl` 缺失时回退 `title` 摘要。
- 哈希用稳定算法（如 SHA-256 取前若干 hex 字符）置于 `core/repository/mapper`（或 `core/util`）的纯函数，**仅依赖输入**、不引入随机/时间，保证跨进程跨次调用稳定。
- **理由**：日报条目无远端 id，去重与「同一条目不重复收藏」全靠 `entryKey` 稳定。`date` 入 key 避免跨日同源链接撞车。
- **备选**：用 `hashCode()`。**否决**：`String.hashCode()` 跨 JVM 实现/版本不保证一致，且非加密哈希碰撞面更大；显式摘要更可控、可测。

### D3：精选缓存按 `queryKey` 分桶 + `sortIndex` 保序

- `queryKey` 由 `mode + category + q + since + take` 规范化拼接后取稳定摘要；同一组合恒定一个 key（与 `CacheMetaEntity.queryKey` 一致，使缓存条目与其 ETag 同键）。
- `FeedItemEntity` 带 `queryKey` 与 `sortIndex`（服务端返回序）；读取按 `queryKey` 过滤、`sortIndex` 升序。
- **理由**：开发计划「每个组合独立 queryKey」「Room-backed 列表」。分桶让分类切换/搜索互不污染；`sortIndex` 保留服务端聚类顺序（不可用 `publishedAt` 重排，精选是服务端编排结果）。
- **备选**：所有精选共一张表、靠字段过滤。**否决**：翻页 append、ETag 对应关系、清桶都更难表达。

### D4：ETag/304 在 Repository 编排，网络层只传值

- `SelectedRepository.loadPage(query)`：从 `CacheMetaEntity` 取该 `queryKey` 的 `etag` → 调 `AiHotApi.getItems(query, etag)`：
  - `NotModified` → 不写库，直接读本地缓存返回（缓存命中）。
  - `Success(body, etag)` → 写 `FeedItemEntity`（首页替换/翻页 append）、更新 `CacheMetaEntity`(`etag`,`nextCursor`)。
- **理由**：网络层（D3 of P0-3）已明确「ETag 存取由调用方负责」。Repository 是 query→缓存→ETag 三者的唯一交汇点。
- **注意**：本层只做「取一页」的原子语义；多页串行 + 200ms 间隔属 P0-6 的 `RemoteMediator`。

### D5：`DailyRepository` 承担 404 昨日回落的**数据编排**

- `getDaily()`：`try getLatestDaily()` → 成功则写缓存、返回 `DailyResult(report, fallback=false)`；`catch NotFound` → 读昨日缓存，无缓存再 `getDaily(yesterday)`；得到则返回 `fallback=true`，否则返回明确空/错误态。
- 回落是**数据决策**（哪份数据），不是 UI 决策（怎么提示），故放 Repository，符合单向数据流；P0-5 ViewModel 只读 `fallback` 标记渲染提示。
- **备选**：让 P0-5 ViewModel `catch` 404 自己回落。**否决**：把数据源选择泄漏到 UI 层，违反分层；且日报/存档/Widget 多处复用同一回落逻辑时会重复。

### D6：DataStore 用 Preferences，订阅词/搜索历史用 JSON 列表编码

- `appearance`/`fontScale`/`dailyNotificationHour` 存原始值（String/Int），`dailyNotificationEnabled` 存 Boolean。
- `followKeywords`、`searchHistory` **不用** `stringSetPreferencesKey`（Set 不保序），改存 `kotlinx-serialization` 编码的 `List<String>` JSON 字符串：订阅词保添加序；搜索历史在 `SettingsRepository` 写入时做「去重 + 置顶 + 截断 10」后再编码落盘。
- **理由**：开发计划要求历史「最近 10 个」「保序」——天然需要有序结构。复用既有 `kotlinx-serialization-json`，不引新依赖。
- **备选**：换行分隔字符串。可行但需自管转义；JSON 更稳、可测。

### D7：Hilt 模块拆分——Database / DataStore / Repository

- `core/database/di/DatabaseModule`：单例 `AiHotDatabase` + 各 DAO（`@Provides`）。
- `core/datastore/di/DataStoreModule`：单例 `DataStore<Preferences>`（`PreferenceDataStoreFactory`，固定文件名）。
- `core/repository/di/RepositoryModule`：用 `@Binds` 把接口绑定到实现（`DailyRepository`→`DailyRepositoryImpl` 等）。
- **理由**：与既有 `NetworkModule` 风格一致；按 core 子包归置模块，便于定位。

### D8：Repository 暴露接口、依赖注入 DAO/DataStore/`AiHotApi`

- 每个 Repository 定义接口 + `Impl`；`Impl` 注入 DAO、`AiHotApi`、（`SettingsRepository` 注入）`DataStore`、`@IoDispatcher CoroutineDispatcher`。
- 所有 IO（DAO 写读、网络、DataStore）切到 IO Dispatcher；读流以 `Flow` 暴露（收藏列表、偏好）。
- **理由**：接口便于测试替身与 P0-6 包装；注入 Dispatcher 便于 `runTest` 控制（提供一个 `@IoDispatcher` qualifier，默认 `Dispatchers.IO`）。

### D9：P0 不做 schema 迁移，建库即最新

- `Room.databaseBuilder` 不配迁移，必要时 `fallbackToDestructiveMigration`（缓存可重建，丢失无害——收藏/设置在 DataStore 与 `FavoriteEntity`，但 destructive 会清表）。
- **澄清**：因 `FavoriteEntity` 也在该库，未来真正改 schema 时需写迁移而非 destructive；P0 首版无历史库，本次不引入迁移基础设施（YAGNI）。后续首次改 schema 的变更负责补迁移。
- **理由**：P0 无存量用户、无历史库；提前搭迁移框架是过度设计。

### D10：测试——Robolectric 在 `app/src/test` 跑 Room/DataStore in-memory（已与用户确认）

- Room：`Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ...)`，Robolectric 提供 Android 运行时，测试留在 JVM `testDebugUnitTest`、无需设备、可进 CI。
- DataStore：`PreferenceDataStoreFactory.create { tmpFolder.newFile() }` 配 `runTest` 的调度，临时文件隔离。
- mapper / `entryKey` / 时间·分类解析：纯 JVM 单测，无需 Robolectric。
- Repository：用内存 DAO（真实 Room in-memory）或 fake `AiHotApi`（MockEngine 或手写假实现）组合，覆盖 404 回落、304 复用、收藏去重、清缓存边界。
- **理由**：AGENTS「数据层优先单测、成本低」。Robolectric 让「Room in-memory」验收在快测里跑，统一测试入口为 `:app:testDebugUnitTest`。
- **风险**：Robolectric 与 Room/AGP 版本耦合——选与当前 AGP 9 / SQLite 兼容的 Robolectric 线，首次 `:app:testDebugUnitTest` 失败时据日志统一调版本。

## Risks / Trade-offs

- **Robolectric 与 AGP 9 / Room 版本不匹配** → 版本进 Version Catalog，选兼容线；`testDebugUnitTest` 失败时一处调整；必要时个别 DAO 测试可临时退化为 androidTest 兜底（不改变默认策略）。
- **`entryKey` 哈希碰撞导致误去重** → 用 SHA-256 摘要 + `date`/`item:` 前缀，碰撞概率可忽略；以「同输入恒定、异输入不同」单测锁定。
- **`queryKey` 规范化不一致**（同语义 query 生成不同 key，缓存命不中）→ 规范化函数集中一处（排序/空值处理/编码统一），并单测「等价 query 同 key、不同 query 异 key」。
- **`fallbackToDestructiveMigration` 误清 `FavoriteEntity`** → D9 已澄清：首次改 schema 时改用正式迁移；本次无 schema 变更、无存量库，风险不发生；在 DatabaseModule 注释写明此约束防后人误用。
- **DataStore 搜索历史并发写竞态**（去重+截断是读改写）→ 写入走 DataStore `edit{}` 事务（原子读改写），不在外部先读后写。
- **日报回落语义渗到 UI** → 回落标记作为 Repository 返回模型的字段，ViewModel 只读不判网络码；以「404→fallback=true」单测固定契约。
- **清缓存事务性**（多表删除部分失败）→ 清缓存在单个 Room `@Transaction`（或 `withTransaction`）内删多表，保证要么全清要么不动，且物理上不触及 `FavoriteEntity` 表。

## Open Questions

- `AiHotEntry.publishedAt` 用 `kotlinx.datetime.Instant` 还是 `java.time.Instant`？默认：与网络层 `kotlinx-datetime` 一致用 `kotlinx.datetime.Instant`，统一时间类型来源。
- 精选「翻页 append」的去重粒度（同 `queryKey` 内 `id` 去重）是否在 P0-4 落地？默认：本层按 `sortIndex` 顺序 append + `id` 主键冲突替换即可；跨页严格去重交由 P0-6 `RemoteMediator`。
- 日报回落「请求昨日日期」是否每次 404 都打网络？默认：先查昨日缓存，命中即用、未命中才 `getDaily(yesterday)`，避免每次冷启动都额外请求。

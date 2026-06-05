## 1. 依赖与构建配置

- [x] 1.1 在 `gradle/libs.versions.toml` 新增 Room（`androidx.room:room-runtime`/`room-ktx`/`room-compiler`，选与 AGP 9 / Kotlin 2.2.x 兼容的稳定版本）与 `androidx.datastore:datastore-preferences` 的版本与库别名
- [x] 1.2 在 `libs.versions.toml` 新增测试依赖别名：`org.robolectric:robolectric`、`androidx.test:core`（或 `core-ktx`，供 `ApplicationProvider`）
- [x] 1.3 在 `app/build.gradle.kts` 引入上述 `implementation`（Room runtime/ktx、DataStore）、`ksp(libs.room.compiler)`、`testImplementation`（Robolectric、test core）；Room 用 **KSP**（不用 KAPT）
- [x] 1.4 在 `app/build.gradle.kts` 按需开启 `testOptions { unitTests { isIncludeAndroidResources = true } }` 以支持 Robolectric
- [x] 1.5 确认 `./gradlew :app:assembleDebug` 与 `./gradlew :app:testDebugUnitTest` 仍构建/运行成功（空跑基线）

## 2. 领域模型（core/model，D1）

- [x] 2.1 定义 `AiHotCategory` 枚举（5 个公开分类，带 `apiSlug`；提供 `fromSlug(slug): AiHotCategory?`，未知/空返回 null），写类级与枚举值 KDoc 说明「只用 5 个公开分类」
- [x] 2.2 定义 `EntryOrigin`（`DAILY`/`ITEM`），KDoc 说明用途（区分两种 shape 来源、驱动 entryKey 策略）
- [x] 2.3 定义 `AiHotEntry`（`entryKey`/`itemId`/`url`/`title`/`summary`/`sourceName`/`publishedAt: Instant?`/`category: AiHotCategory?`/`origin`），类级 KDoc 说明「日报与精选条目都归一为本模型」

## 3. mapper 与 key 工具（core/repository/mapper，D1、D2、D3）

- [x] 3.1 实现稳定哈希工具（如 SHA-256 取前 N 位 hex 的纯函数），KDoc 说明「为何不用 String.hashCode（跨 JVM 不稳定）」
- [x] 3.2 实现 `entryKey` 派生：`item:<id>`；日报条目 `daily:<date>:<sourceUrl 哈希；缺失回退 title 哈希>`，KDoc 说明日报条目无远端 id 的约束
- [x] 3.3 实现 `queryKey` 规范化函数：由 `mode+category+q+since+take` 规范拼接后取稳定摘要；KDoc 说明「等价 query 必须同 key」，集中此一处避免散落
- [x] 3.4 实现时间解析工具：ISO 字符串 → `kotlinx.datetime.Instant?`，失败/缺失返回 `null`（不抛异常），KDoc 说明「一条脏数据不击穿整页」
- [x] 3.5 实现 DTO→Entity mapper：`ItemDto`→`FeedItemEntity`（带 `queryKey`/`sortIndex`）、`DailyReportDto`→`DailyEntity`/`DailySectionEntity`/`DailyEntryEntity`
- [x] 3.6 实现 Entity→`AiHotEntry` mapper（解析时间与分类、填 `origin`、派生/读取 `entryKey`）

## 4. Room 缓存层（core/database，local-cache spec，D3、D7、D9）

- [x] 4.1 定义实体：`DailyEntity`、`DailySectionEntity`（含 `sectionIndex` 保序）、`DailyEntryEntity`、`FeedItemEntity`（`queryKey`/`sortIndex`）、`FavoriteEntity`（`entryKey` 唯一）、`CacheMetaEntity`（`queryKey` 主键、`etag`/`nextCursor`）；数据类字段自明可不逐个注释，但每个类写类级 KDoc 说明整体约束
- [x] 4.2 实现 `DailyDao`：按日期整体写入（report+sections+entries，覆盖旧数据）、按日期读回（分节按 `sectionIndex` 保序）、删除全部日报缓存
- [x] 4.3 实现 `FeedItemDao`：按 `queryKey` 写入（首页替换 / 翻页 append）、按 `queryKey` 读（`sortIndex` 升序）、删除全部精选缓存
- [x] 4.4 实现 `FavoriteDao`：插入（`entryKey` 冲突忽略/替换，保证去重）、删除（取消收藏）、按 `entryKey` 查在否、列表 `Flow`
- [x] 4.5 实现 `CacheMetaDao`：按 `queryKey` upsert `etag`/`nextCursor`、读、删除全部
- [x] 4.6 定义 `AiHotDatabase`（含全部实体与 DAO），不配 schema 迁移；在 DatabaseModule 注释写明「`FavoriteEntity` 同库，未来改 schema 必须写迁移而非 destructive」（D9）
- [x] 4.7 实现「清除缓存」DAO/事务：在单个 `@Transaction`/`withTransaction` 内删日报+精选+CacheMeta，物理上不触及 `FavoriteEntity`
- [x] 4.8 新增 `DatabaseModule`（Hilt）：单例提供 `AiHotDatabase` 与各 DAO

## 5. DataStore 偏好层（core/datastore，user-preferences spec，D6、D7）

- [x] 5.1 定义偏好 keys：`appearance`(String)、`fontScale`(Int)、`dailyNotificationEnabled`(Boolean)、`dailyNotificationHour`(Int)、`followKeywords`(String/JSON)、`searchHistory`(String/JSON)，附默认值常量
- [x] 5.2 新增 `DataStoreModule`（Hilt）：单例提供 `DataStore<Preferences>`（`PreferenceDataStoreFactory`，固定文件名）
- [x] 5.3 实现订阅词/搜索历史的 JSON 编解码（`kotlinx-serialization` `List<String>`），KDoc 说明「为何不用 stringSet（不保序）」

## 6. Repository 层（core/repository，repository spec，D4、D5、D8）

- [x] 6.1 提供 `@IoDispatcher` qualifier 与默认 `Dispatchers.IO`（供 Repository 注入、测试可替换）
- [x] 6.2 定义四个 Repository 接口：`DailyRepository`、`SelectedRepository`、`FavoriteRepository`、`SettingsRepository`，public 成员写 KDoc（用途、调用约束、可能状态）
- [x] 6.3 实现 `SettingsRepositoryImpl`：偏好以 `Flow` 暴露 + 写入；搜索历史写入走 DataStore `edit{}` 事务做「去重+置顶+截断 10」（D6）
- [x] 6.4 实现 `FavoriteRepositoryImpl`：按 `AiHotEntry` 收藏/取消，`entryKey`（或 url）去重，列表 `Flow`，离线可读
- [x] 6.5 实现 `SelectedRepositoryImpl.loadPage(query)`：读 `CacheMetaEntity` 的 etag→`getItems(query, etag)`；`NotModified`→读本地缓存返回、不写库；`Success`→写 `FeedItemEntity` + 更新 `CacheMetaEntity`(etag/nextCursor)（D4）；KDoc 说明「304 复用本地、不覆盖」
- [x] 6.6 实现 `DailyRepositoryImpl.getDaily()`：成功→写缓存返回 `fallback=false`；`catch NotFound`→读昨日缓存，无则 `getDaily(yesterday)`，命中返回 `fallback=true`，否则明确空/错误态（D5）；KDoc 说明「404=当期未生成、回落是数据决策」
- [x] 6.7 实现清除缓存编排（在 Repository 暴露），调用第 4.7 的事务，保护 `FavoriteEntity` 与 DataStore 偏好
- [x] 6.8 新增 `RepositoryModule`（Hilt）：用 `@Binds` 绑定四个接口到实现

## 7. 单元测试（Robolectric / JVM，D10）

- [x] 7.1 mapper / key 纯 JVM 测试：`entryKey`（item 用 id、日报同输入恒定、缺 sourceUrl 回退 title）、`queryKey`（等价 query 同 key、不同 query 异 key）、时间解析（合法→Instant、非法/缺失→null）、分类 slug→枚举（含未知→null）
- [x] 7.2 Room（Robolectric in-memory）测试：日报写入后按日期读回且分节保序、同日期重写覆盖、精选按 `queryKey` 分桶 + `sortIndex` 保序、CacheMeta 按 queryKey 存取 etag/nextCursor
- [x] 7.3 Room 收藏测试：写入后离线可读、同 `entryKey` 不重复、取消收藏
- [x] 7.4 清除缓存测试：清缓存后日报/精选/CacheMeta 空、`FavoriteEntity` 行数不变
- [x] 7.5 DataStore 测试（临时文件 + `runTest`）：偏好写读与默认值、订阅词保序、搜索历史去重+置顶+上限 10、清缓存后偏好不变
- [x] 7.6 Repository 测试：`DailyRepository` 404 回落昨日并标记 `fallback=true`（含昨日缓存命中 / 请求昨日两路径）、`SelectedRepository` 304 复用缓存不覆盖 / 200 更新缓存与 etag、`FavoriteRepository` 去重
- [x] 7.7 运行 `./gradlew :app:testDebugUnitTest` 与 `:app:assembleDebug`，确认全部通过；按需 `./gradlew :app:detekt` 确认新增公开 API 的 KDoc 关卡通过

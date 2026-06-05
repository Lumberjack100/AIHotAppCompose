## 1. 依赖与构建配置

- [x] 1.1 在 `gradle/libs.versions.toml` 声明 Ktor 3.x（`ktor-client-core`/`ktor-client-okhttp`/`ktor-client-content-negotiation`/`ktor-serialization-kotlinx-json`/`ktor-client-logging`）、`kotlinx-serialization-json`、`kotlinx-datetime` 的版本与库别名，并新增 `kotlin-serialization` 插件别名（选与 Kotlin 2.2.x 兼容的稳定组合）
- [x] 1.2 在 `libs.versions.toml` 补充测试依赖别名：`ktor-client-mock`、`junit`、`kotlinx-coroutines-test`
- [x] 1.3 在 `app/build.gradle.kts` 应用 `kotlin-serialization` 插件，启用 `buildFeatures { buildConfig = true }`，通过 catalog 别名引入上述 `implementation` 与 `testImplementation` 依赖
- [x] 1.4 在 `AndroidManifest.xml` 声明 `android.permission.INTERNET`
- [x] 1.5 确认 `./gradlew :app:assembleDebug` 仍构建成功，且 `BuildConfig` 已生成

## 2. DTO 与查询模型（D6、D7）

- [x] 2.1 在 `core/network/dto` 定义 items 相关 DTO：`ItemListDto`（`count`/`hasNext`/`nextCursor`/`items`）、`ItemDto`（`id`/`title`/`title_en`/`url`/`source: String`/`publishedAt: String?`/`summary`/`category`），时间字段保留为 `String?`
- [x] 2.2 在 `core/network/dto` 定义日报 DTO：`DailyReportDto`（含 `lead`/`sections`/`flashes`）、`DailyReportSectionDto`（`label`/`items`）、section item（`title`/`summary`/`sourceUrl`/`sourceName`，无远端 id）、`DailyReportFlashDto`、`DailyEntriesDto`（`count`/`items`）及其条目（`date`/`generatedAt`/`leadTitle`/`leadParagraph`）
- [x] 2.3 为所有 DTO 标注 `@Serializable`，对 JSON key 与 Kotlin 命名不一致处（如 `title_en`）用 `@SerialName`；为「`source` 必须当字符串」「时间字段不在此解析」写 KDoc
- [x] 2.4 定义 `ItemQuery(mode: ItemMode = SELECTED, category: String? = null, since: String? = null, take: Int = 50, cursor: String? = null, q: String? = null)` 与 `ItemMode` 枚举；KDoc 说明 cursor 为 opaque token、category 为 API slug（领域枚举留待 P0-4）

## 3. 错误模型与响应包装（D2、D3）

- [x] 3.1 定义 `sealed class AiHotApiException`：`BadRequest`(400)、`NotFound`(404)、`RateLimited`(429/503)、`Network`(IO/超时)、`Unexpected`(其余)；KDoc 说明日报 404 = 未生成、限流当前以 503 表达
- [x] 3.2 定义 `sealed interface ItemListResponse`：`Success(body: ItemListDto, etag: String?)` 与 `NotModified`；KDoc 说明 304 是「未变更」正常结果（非异常）

## 4. Ktor Client 与 AiHotApi 实现（D1、D3、D4、D5、D8、D9）

- [x] 4.1 实现 client 构建函数（engine 可注入，便于测试替换 MockEngine）：`defaultRequest` 注入 base URL `https://aihot.virxact.com`、浏览器 `User-Agent` 常量（KDoc：不带会 403）、`Accept: application/json`；安装 `ContentNegotiation`（kotlinx-json，`ignoreUnknownKeys = true`）
- [x] 4.2 安装 `HttpRequestRetry`：仅对 429/503 重试，`maxRetries` 取小值（如 2），指数退避夹在 1–2s；KDoc 说明只退避限流、不重试 400/404
- [x] 4.3 实现统一错误映射：把非 2xx/304 响应与 IO 异常映射为 `AiHotApiException`（集中一处，避免散落判断）
- [x] 4.4 定义并实现 `AiHotApi`：`getLatestDaily()`、`getDaily(date: LocalDate)`（格式化为 `YYYY-MM-DD` 拼路径）、`getDailies(take: Int)`，分别解析为对应 DTO，404 抛 `NotFound`
- [x] 4.5 实现 `getItems(query: ItemQuery, etag: String?): ItemListResponse`：按非空维度编码 query（空值不出现）、cursor 原样回传；`etag` 非空时带 `If-None-Match`；**先判 status**：304→返回 `NotModified` 且不调用 `.body()`，200→解析 `ItemListDto` 并读 `ETag` 返回 `Success`
- [x] 4.6 为 `getItems` 的 304 短路、query 编码、ETag 语义写 KDoc（解释「为什么 304 不解析 body」）

## 5. 依赖注入（D8）

- [x] 5.1 新增 Hilt `NetworkModule`：以单例提供配置好的 `HttpClient` 与 `AiHotApi`；仅在 `BuildConfig.DEBUG` 为真时 `install(Logging)`
- [x] 5.2 为模块写 KDoc，说明 Logging 仅 Debug 启用的原因（避免生产泄露请求内容）

## 6. 单元测试（D10）

- [x] 6.1 新建 `app/src/test` 源集；准备测试辅助：用 MockEngine + 生产同配置构建可测 client，准备取自 openapi 示例的 items / daily JSON fixture
- [x] 6.2 测试请求头：任意调用带浏览器 `User-Agent` 与 `Accept: application/json`
- [x] 6.3 测试 items query 编码：完整 query 全部出现且 cursor 原样；仅 `take` 时其余空维度不出现
- [x] 6.4 测试 304：MockEngine 返回 304 空 body 时，`getItems` 返回 `NotModified` 且**不**触发 JSON 反序列化（不抛序列化异常）
- [x] 6.5 测试 200：`getItems` 返回 `Success`，携带解析后的 `ItemListDto` 与响应 `ETag`
- [x] 6.6 测试错误映射：daily 404→`NotFound`、400→`BadRequest`、503/429→（重试耗尽后）`RateLimited`
- [x] 6.7 测试退避重试：首次 503、随后 200 → 自动重试后返回 `Success`；404 不触发限流重试
- [x] 6.8 运行 `./gradlew :app:testDebugUnitTest` 与 `:app:assembleDebug`，确认全部通过

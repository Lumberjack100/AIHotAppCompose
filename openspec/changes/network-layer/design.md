## Context

P0-1/P0-2 已交付可编译启动的骨架 + 设计系统 + 导航，各 Tab 仍为占位页。本变更落地开发计划 P0-3「网络层」，为 P0-4（Room/Repository/mapper）与各数据驱动 Tab 提供 AI HOT 公开 API 的访问基线。

约束来源：

- **AGENTS.md / 开发计划**：单 `app` module 按 package 分层；网络用 **Ktor + kotlinx.serialization**（不自研网络层）；三层模型分离（DTO / Entity / Model 各自定义）；YAGNI；Logging 仅 Debug 开启；base URL 固定 `https://aihot.virxact.com`。
- **公开 API 契约**（`docs/接口文档/openapi.yaml`）的一批**非直觉约束**，是本层存在的核心理由：
  - `/api/public/*` 不带浏览器 UA 会被 **403**。
  - `/api/public/items` 支持 weak ETag，**304 空 body**，按 query 组合各存一份 last-ETag。
  - `cursor` 是 opaque token，**原样回传**，失效会静默回首屏（不报错）。
  - `/api/public/daily` 早晨可能 **404**（日报未生成）。
  - 限流当前以 **503**（未来 429）表达，Agent 应**串行 + 翻页 200ms 间隔 + 退避 1–2s 重试**。
  - `Item.source` 是**字符串**（不要和老 `/feed` 的 source 对象混用）。
- **现有工程事实**：`minSdk=26`、`JVM_17`、Hilt+KSP 已就位；`app/build.gradle.kts` 未启用 `buildConfig`、无单元测试源集（仅 `androidTest`）、无测试依赖。

关键边界张力：`ItemQuery.category` 与领域枚举 `AiHotCategory`、DTO 时间字段与领域 `Instant`、ETag 的持久化——这些都横跨 P0-3/P0-4。本设计的原则是 **P0-3 只做「传输 + 原始 shape + 错误/缓存语义」，把「解析为领域类型 + 持久化 + 业务编排」留给 P0-4**。

## Goals / Non-Goals

**Goals:**

- 一个 Hilt 单例 `HttpClient`：固定 base URL、默认浏览器 UA + `Accept: application/json`、JSON 协商（`ignoreUnknownKeys`）、Debug 限定日志。
- `AiHotApi` 四端点契约 + `ItemQuery` 入参 + 与 Entity/Model 分离的 DTO。
- HTTP 状态 → 领域错误（sealed 异常）；304 → 「未变更」结果且不解析 body；200 → 携带 ETag 的成功结果。
- 429/503 退避 1–2s 自动重试，限制最大次数；400/404 不触发。
- Ktor MockEngine 单元测试覆盖：UA 头、items query 编码、304 不解析 body、404 映射、退避重试。

**Non-Goals:**

- 不定义领域模型 `AiHotEntry` / `AiHotCategory`、不写 DTO→Entity→Model mapper（P0-4）。
- 不持久化 ETag（`CacheMetaEntity`）、不实现 daily「昨日回落」业务编排（P0-4/P0-5）。
- 不接入 Paging、不在网络层做翻页 200ms 间隔的串行编排（那是 Repository/Paging 的职责，本层只保证单次调用语义；间隔约束在 P0-6 RemoteMediator 落地）。
- 不实现 HttpCache 磁盘缓存（缓存由 Room 承载，见 D3）。

## Decisions

### D1：Ktor 引擎用 OkHttp engine

- `HttpClient(OkHttp)`。OkHttp 在 Android 上最成熟，HTTP/2、连接池、超时配置完善，与后续 Coil（同 OkHttp 栈）一致。
- **备选**：CIO（纯 Kotlin）/ Android engine。**否决**：CIO 在 Android 上 TLS/代理细节不如 OkHttp 稳；Android engine 功能较弱。引擎差异被 Ktor 抽象，后续可换。

### D2：错误模型——sealed 异常层级 + items 304 用结果包装

- 定义 `sealed class AiHotApiException : Exception`：`BadRequest`(400)、`NotFound`(404)、`RateLimited`(429/503)、`Network`(IO/超时)、`Unexpected`(其余)。日报方法 404 抛 `NotFound`，供 P0-5 昨日回落 `catch`。
- **304 不走异常**，因为它是缓存命中的**正常**结果。`getItems` 返回 `sealed interface ItemListResponse { data class Success(val body: ItemListDto, val etag: String?); object NotModified }`（对应开发计划里的 `ItemListResponse` 命名，区别于 DTO `ItemListDto`）。
- **理由**：异常表达「出错」，304 表达「没变化」——语义不同。把 304 塞进异常会让上层用 try/catch 处理正常流程，别扭且易错。
- **备选**：全部用 `Result<T>` / sealed result。**否决**：daily/dailies 的失败种类用类型化异常 + 协程惯用 try/catch 更简洁；只有 items 因有「304 无 body」这一正常分支才需要结果包装。混合策略各取所长。

### D3：304 与缓存——手工 `If-None-Match` + 状态判定，不启用 HttpCache 插件

- `getItems` 设 `expectSuccess = false`（或局部覆盖），拿到 `HttpResponse` 后**先判 `status`**：304 → 直接返回 `NotModified`（**不调用 `.body()`**）；200 → `response.body<ItemListDto>()` + 读 `ETag` 头。
- ETag 的存储/读取由调用方（P0-4 `CacheMetaEntity`，按 query hash 作 key）负责，本层只「接收 etag 入参、回传响应 etag」。
- **不启用 Ktor `HttpCache` 插件**：本项目缓存以 **Room** 为权威（开发计划明确「缓存优先回显 + Room-backed Pager」），HttpCache 的内存/磁盘缓存会与 Room 形成双缓存、难以表达「按 query 维度存 ETag」。
- **备选**：用 `HttpCache` 自动处理 304。**否决**：与 Room 缓存策略冲突，且无法满足「每个 query 组合各存一份 last-ETag」。

### D4：退避重试用 Ktor `HttpRequestRetry` 插件

- 安装 `HttpRequestRetry`：`retryOnServerErrors`/`retryIf { status==429||503 }`，`maxRetries` 取小值（如 2），`exponentialDelay`/`constantDelay` 落在 1–2s 区间。
- **仅对 429/503 重试**；400/404 等不重试（`retryIf` 精确匹配状态）。
- **理由**：官方插件已实现退避语义，无需自研；契约明确「退避 1–2s」。
- **注意**：`HttpRequestRetry` 与「304 手工判定」共存——重试只针对 429/503，304/200 不触发重试。

### D5：默认头注入用 `defaultRequest` + 常量 UA

- `defaultRequest { url(BASE_URL); header(UserAgent, BROWSER_UA); accept(Json) }`。`BROWSER_UA` 为常量浏览器 UA 字符串，附 KDoc 说明「不带会 403」——防止后人「优化」掉。
- **备选**：用 `UserAgent` 插件。两者等价；`defaultRequest` 能同时收口 base URL + Accept，集中一处更清晰。

### D6：DTO 时间字段保留为 String，`source` 为 String

- DTO 的 `publishedAt`/`generatedAt`/`windowStart`/`windowEnd`/`date` 等**保留为 `String?`**，不在网络层解析为 `Instant`/`LocalDate`。解析为领域时间类型是 P0-4 mapper 的职责（三层分离）。
- `Item.source` 声明为 `String`（契约红线，不与老 `/feed` 的对象 source 混用）。
- **理由**：网络层只负责「忠实搬运 API shape」；过早解析会把领域决策（时区、容错、回落）前置到传输层，且 P0-4 改 mapper 时不该回头改 DTO。

### D7：`ItemQuery.category` 用 String slug，`mode` 用枚举

- `ItemQuery(mode: ItemMode = SELECTED, category: String? = null, since: String? = null, take: Int = 50, cursor: String? = null, q: String? = null)`。`ItemMode` 是小枚举（`SELECTED`/`ALL`，因默认值与语义重要）；`category` 传 API slug 字符串。
- **理由**：5 个分类的**领域枚举 `AiHotCategory` 属 P0-4**。在 P0-3 再定义一个 category 枚举会与之重复、且很可能在 P0-4 返工。用 slug String 传递既满足「query 正确编码」验收，又不跨越里程碑。slug 常量可在 P0-4 与 `AiHotCategory` 统一。
- **备选**：现在就定义分类枚举。**否决**：违反 YAGNI 与里程碑边界。

### D8：Debug 限定日志——启用 `buildConfig` 按 `BuildConfig.DEBUG` 安装 Logging

- `app/build.gradle.kts` 开 `buildFeatures { buildConfig = true }`；`NetworkModule` 在 `BuildConfig.DEBUG` 为真时 `install(Logging){ level = LogLevel.ALL/HEADERS }`，否则不装。
- **理由**：契约要求「Logging 仅 Debug 开启，避免生产泄露请求内容」。`BuildConfig.DEBUG` 是最直接的判定，无需引入 build-type 专属源集。
- **备选**：`debug`/`release` 源集分别提供 module。**否决**：为一个布尔开关拆源集过重（YAGNI）。

### D9：`getDaily(date)` 入参用 kotlinx-datetime `LocalDate`

- 与开发计划签名一致；格式化为 `YYYY-MM-DD` 拼路径。引入 `kotlinx-datetime`（后续领域 `Instant` 也会用）。
- **备选**：`java.time.LocalDate`（minSdk 26 可用）。可行，但 `kotlinx-datetime` 与 kotlinx.serialization 生态一致、便于将来跨端，且统一时间类型来源。二者皆可，取 kotlinx 以统一。

### D10：测试——新建 `app/src/test` + Ktor MockEngine

- 新增单元测试源集与依赖（`junit`、`kotlinx-coroutines-test`、`ktor-client-mock`）。用 MockEngine 构造与生产同配置的 client（抽出 client 构建为可测函数，engine 可替换），断言：UA 头存在、items query 编码、304 分支不读 body（MockEngine 返回 304 空 body 时校验返回 `NotModified` 且不抛序列化异常）、404→`NotFound`、503→重试后成功 / 重试耗尽→`RateLimited`。
- **理由**：契约的非直觉约束最易回归，单测成本最低（AGENTS 测试金字塔「数据层优先单测」）。

## Risks / Trade-offs

- **Ktor / OkHttp / serialization 版本与 AGP 9 / Kotlin 2.2 不匹配** → 版本进 Version Catalog，选与 Kotlin 2.2.x 兼容的 Ktor 3.x 稳定线；`:app:assembleDebug` + `:app:testDebugUnitTest` 失败时据日志在一处调整。
- **`HttpRequestRetry` 与手工 304 判定相互干扰**（如重试把 304 也吞了）→ `retryIf` 精确限定 429/503；测试单独覆盖「304 不重试、503 才重试」。
- **`expectSuccess` 全局关闭导致其它端点错误不抛** → 错误映射集中在一处 `ResponseValidator`/封装函数：统一把非 2xx/304 映射为 `AiHotApiException`，避免散落判断。
- **浏览器 UA 字符串过期/被识别** → 用一个常见稳定的桌面浏览器 UA 常量并加 KDoc；如遇 403 再迭代，不在本层做 UA 轮换（YAGNI）。
- **DTO 字段与真实响应偏差**（契约 vs 线上）→ `ignoreUnknownKeys = true` + 关键字段可空；测试 fixture 取自 openapi 示例，后续真机联调时据实修正可空性。
- **启用 `buildConfig` 影响既有构建** → 仅新增一个 buildFeature 开关，风险低；构建后确认 `BuildConfig` 生成且 `:app:assembleDebug` 通过。

## Open Questions

- 浏览器 UA 取固定桌面 Chrome UA 即可，还是需更贴近移动端？默认：固定一个稳定桌面 Chrome UA 常量，遇 403 再调。
- `getItems` 的「未变更」分支是否需要回带「服务端最新 ETag」（304 响应仍带 ETag 头）？默认：`NotModified` 暂不回带（ETag 未变化，沿用旧值即可）；若 P0-4 需要可追加字段。
- 重试退避用固定 1.5s 还是指数（1s→2s）？默认：指数退避并夹在 1–2s（`exponentialDelay` 配 base/max），契约只要求落在该量级。

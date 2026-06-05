## Why

P0-2 已铺好设计系统与导航，但所有 Tab 仍是占位页，App 没有任何真实数据来源。日报 / 精选 / 关注三个核心 Tab 以及 P0-4 的 Room、Repository 都要建立在「能正确、稳定地访问 AI HOT 公开 API」之上。本变更落地开发计划 P0-3：先把网络层这块地基铺好——而且公开 API 有一批**非直觉约束**（必带浏览器 UA、304 不解析 body、daily 404、429/503 退避、items 串行翻页），必须在最底层一次收口，避免后续每个 Repository 各自踩坑。

## What Changes

- **Ktor Client 落地**：建立统一 `HttpClient`，base URL 固定 `https://aihot.virxact.com`，默认注入浏览器 User-Agent 与 `Accept: application/json`；接入 `ContentNegotiation` + kotlinx.serialization；`Logging` 仅在 Debug 包启用。
- **DTO 定义**：按公开 API 契约定义网络层 DTO（`ItemListDto`/`ItemDto`、`DailyReportDto` 及其 section/lead/flash、`DailyEntriesDto`），与 Room Entity、UI Model **分开定义**；DTO 的时间字段保留为原始 ISO 字符串，解析交由 P0-4 的 mapper。
- **`AiHotApi` 接口与实现**：定义 `getLatestDaily()` / `getDaily(date)` / `getDailies(take)` / `getItems(query, etag)` 四个方法及 `ItemQuery` 入参模型（mode/category/since/take/cursor/q）。
- **错误与缓存语义映射**：把 400/404/429/503 与网络/IO 异常映射成领域错误（sealed 异常层级），把 **304** 映射成「未变更」结果（不解析 body）；`getItems` 返回携带 ETag 的响应包装，支持下次带 `If-None-Match`。
- **退避重试**：为 429/503 配置 1–2 秒退避重试（识别 nginx 当前以 503 表达限流的事实）。
- **依赖注入**：用 Hilt 提供 `HttpClient` 与 `AiHotApi` 单例。
- **构建与依赖**：在 Version Catalog 新增 Ktor / kotlinx-serialization / kotlinx-datetime 及测试依赖；启用 `buildConfig` 以便按 `BuildConfig.DEBUG` 控制日志；新增 `app/src/test` 单元测试源集。
- **单元测试**：用 Ktor MockEngine 覆盖请求头、items query 编码、304 不解析 body、404 映射为日报未生成、429/503 退避重试。

## Capabilities

### New Capabilities
- `network`: AI HOT 公开 API 的网络访问层——统一的 Ktor Client（浏览器 UA、JSON 协商、Debug 日志）、四个端点的 `AiHotApi` 契约与 DTO、HTTP 状态到领域错误/缓存语义的映射（304/400/404/429/503）、ETag 条件请求与限流退避重试。作为 P0-4 Repository 与各数据驱动 Tab 的远端数据基线。

### Modified Capabilities
<!-- 无。新增 Ktor 等依赖遵循 project-tooling 既有「Version Catalog 集中管理」要求，未改变该 spec 的需求本身。 -->

## Impact

- **新增文件**：`core/network/`——`AiHotApi.kt`（接口）、Ktor 实现、`dto/`（各 DTO）、`ItemQuery.kt`、错误模型（sealed 异常 + `ItemListResponse` 304 包装）、Hilt `NetworkModule.kt`。
- **新增测试**：`app/src/test/`（新建单元测试源集）下的 MockEngine API 测试与测试资源（样例 JSON / fixture）。
- **依赖**：Version Catalog 新增 `ktor-client-core`、`ktor-client-okhttp`、`ktor-client-content-negotiation`、`ktor-serialization-kotlinx-json`、`ktor-client-logging`、`kotlinx-serialization-json`、`kotlinx-datetime`，以及测试用 `ktor-client-mock`、`junit`、`kotlinx-coroutines-test`；新增 `kotlin-serialization` 插件。
- **构建配置**：`app/build.gradle.kts` 启用 `buildConfig = true`，新增上述 `implementation` / `testImplementation` 依赖；应用 serialization 插件。
- **网络权限**：`AndroidManifest.xml` 新增 `android.permission.INTERNET`。
- **不在本次范围**：领域模型 `AiHotEntry` / `AiHotCategory`、DTO→Entity→Model 的 mapper、ETag 的实际持久化（`CacheMetaEntity`）、daily 404 的「昨日回落」业务编排、Paging 接入——均属 P0-4 起的里程碑，本次只提供其所依赖的 API 契约与错误/缓存语义。

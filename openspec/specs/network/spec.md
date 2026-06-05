# network Spec

## Purpose

`network` 模块负责所有与公开 API（`https://aihot.virxact.com`）的通信，包括 Ktor HttpClient 配置、DTO 定义、查询参数编码、ETag 条件请求、HTTP 错误到领域异常的映射、限流退避重试，以及通过 Hilt 以单例形式向上层暴露 `AiHotApi`。

---

## Requirements

### Requirement: 统一 Ktor HttpClient 与浏览器 User-Agent

`network` SHALL 提供一个全局共享的 Ktor `HttpClient`，其 base URL 固定为 `https://aihot.virxact.com`。该客户端 SHALL 对所有 `/api/public/*` 请求默认注入一个浏览器形态的 `User-Agent` 请求头与 `Accept: application/json`。客户端 SHALL 通过 `ContentNegotiation` + kotlinx.serialization 解析 JSON，并 SHALL 忽略 DTO 中未声明的额外字段（公开 API 可能新增字段）。`Logging` 插件 SHALL 仅在 Debug 构建启用，Release 构建不得记录请求内容。

#### Scenario: 请求带浏览器 User-Agent 与 JSON Accept 头

- **WHEN** 通过 `AiHotApi` 发起任意 `/api/public/*` 请求
- **THEN** 该请求的 `User-Agent` 为浏览器形态字符串（非默认 Ktor/OkHttp UA），且 `Accept` 头包含 `application/json`

#### Scenario: 响应包含未知字段时不报错

- **WHEN** 服务端返回的 JSON 含有 DTO 未声明的字段
- **THEN** 反序列化成功，未知字段被忽略，不抛出序列化异常

### Requirement: AiHotApi 端点契约与 DTO 分层

`network` SHALL 定义 `AiHotApi` 契约，覆盖四个公开端点：`getLatestDaily()`（`/api/public/daily`）、`getDaily(date)`（`/api/public/daily/{date}`，date 为 `YYYY-MM-DD`）、`getDailies(take)`（`/api/public/dailies`）、`getItems(query, etag)`（`/api/public/items`）。网络层 DTO SHALL 与 Room Entity、UI 领域模型分开定义，DTO 中的时间字段 SHALL 保留为原始 ISO 字符串（不在网络层解析为时间类型）；`Item.source` SHALL 按字符串解析（不得当作对象）。`ItemQuery` SHALL 承载 `mode`、`category`、`since`、`take`、`cursor`、`q` 六个查询维度。

#### Scenario: 解析 items 列表响应

- **WHEN** `/api/public/items` 返回 200 且 body 含 `count`/`hasNext`/`nextCursor`/`items`
- **THEN** 解析为 `ItemListDto`，其中每个条目暴露 `id`/`title`/`url`/`source`/`publishedAt`/`summary`/`category`，且 `source` 为字符串

#### Scenario: 解析日报响应

- **WHEN** `/api/public/daily` 返回 200 且 body 含 `date`/`sections[]`/`lead`/`flashes[]`
- **THEN** 解析为 `DailyReportDto`，其 `sections[].items[]` 暴露 `title`/`summary`/`sourceUrl`/`sourceName`（无远端 id）

#### Scenario: 指定日期日报使用 YYYY-MM-DD 路径

- **WHEN** 以某一日期调用 `getDaily(date)`
- **THEN** 请求路径为 `/api/public/daily/{YYYY-MM-DD}`，日期按该格式编码

### Requirement: items query 参数编码

`getItems` SHALL 将 `ItemQuery` 正确编码为 `/api/public/items` 的查询参数：`mode`、`category`、`since`、`take`、`cursor`、`q`。值为空（null）的维度 SHALL 不出现在 query string 中（依赖服务端默认值，如 `mode` 默认 `selected`、`since` 默认最近 7 天）。`cursor` SHALL 原样回传，不做任何解析或递增。

#### Scenario: 完整 query 全部编码

- **WHEN** 以 `mode=selected`、`category=ai-models`、`take=50`、`q=OpenAI`、`cursor=<token>` 调用 `getItems`
- **THEN** 请求 URL 的 query 包含 `mode=selected`、`category=ai-models`、`take=50`、`q=OpenAI` 以及原样的 `cursor=<token>`

#### Scenario: 空维度不出现在 query 中

- **WHEN** 以仅指定 `take` 的 `ItemQuery`（其余为 null）调用 `getItems`
- **THEN** 请求 query 仅含 `take`，不出现 `category`/`since`/`q`/`cursor` 等空参数

### Requirement: ETag 条件请求与 304 未变更语义

`getItems` SHALL 接受一个可选的 `etag` 入参，非空时以 `If-None-Match` 头随请求发送。当响应为 **304 Not Modified** 时，`getItems` SHALL 返回表示「未变更」的结果且**绝不解析 body**；当响应为 200 时，SHALL 返回携带 `ItemListDto` 与响应 `ETag` 的成功结果，以供调用方按 query 维度各自存储该 ETag。

#### Scenario: 带 If-None-Match 命中 304

- **WHEN** 以非空 `etag` 调用 `getItems` 且服务端返回 304（空 body）
- **THEN** 返回「未变更」结果，且未对响应 body 执行 JSON 反序列化

#### Scenario: 200 返回携带 ETag 的数据

- **WHEN** `getItems` 收到 200 响应且响应头含 `ETag`
- **THEN** 返回成功结果，包含解析后的 `ItemListDto` 与该 `ETag` 值

### Requirement: HTTP 状态到领域错误映射

`network` SHALL 把非成功响应映射为类型化的领域错误（sealed 异常层级），使上层无需感知 HTTP 细节：400 → 参数不合法错误；404 → 「资源不存在」错误（用于表达日报未生成 / 该日无日报）；429 与 503 → 限流错误；网络/IO/超时 → 网络不可用错误；其余非预期状态 → 通用未知错误。日报相关方法（`getLatestDaily`/`getDaily`）在 404 时 SHALL 抛出可被上层识别为「日报未生成」的错误，而非静默返回空对象。

#### Scenario: 日报 404 映射为未生成错误

- **WHEN** `getLatestDaily()` 或 `getDaily(date)` 收到 404
- **THEN** 抛出领域层「资源不存在 / 日报未生成」错误，供 P0-5 的昨日回落逻辑捕获

#### Scenario: 400 映射为参数错误

- **WHEN** 任意端点收到 400（如 since 越界、take 非法）
- **THEN** 抛出「参数不合法」领域错误

#### Scenario: 限流映射为限流错误

- **WHEN** 任意端点收到 429 或 503
- **THEN** 在重试耗尽后抛出「限流」领域错误（而非通用错误）

### Requirement: 限流退避重试

`network` SHALL 对 429 与 503 响应执行带退避的自动重试，退避时长约 1–2 秒，并限制最大重试次数（避免无限重试放大限流）。其他状态码（含 400/404）SHALL 不触发此重试。

#### Scenario: 503 退避后重试成功

- **WHEN** 首次请求返回 503，随后请求返回 200
- **THEN** 客户端在退避约 1–2 秒后自动重试，并最终返回成功结果

#### Scenario: 404 不触发限流重试

- **WHEN** 请求返回 404
- **THEN** 不进行限流退避重试，直接映射为「资源不存在」错误

### Requirement: 通过 Hilt 提供网络单例

`network` SHALL 通过 Hilt 以单例形式提供 `HttpClient` 与 `AiHotApi`，供 P0-4 起的 Repository 注入使用；调用方不得自行构造 `HttpClient`。

#### Scenario: 注入获取 AiHotApi

- **WHEN** 某个 Hilt 组件声明对 `AiHotApi` 的依赖
- **THEN** 由网络层 Hilt 模块提供已配置（base URL、UA、协商、重试）的单例实现

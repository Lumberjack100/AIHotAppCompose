# Spec: repository

## Purpose

Repository 层，编排网络请求与本地缓存，定义统一的领域模型与 mapper，向上层 ViewModel 暴露单一数据来源。

---

## Requirements

### Requirement: 统一领域模型 AiHotEntry 与分类枚举

`repository` SHALL 定义 UI 可复用的领域模型 `AiHotEntry`（含 `entryKey`/`itemId`/`url`/`title`/`summary`/`sourceName`/`publishedAt`/`category`/`origin`）与 `AiHotCategory` 枚举。`AiHotCategory` SHALL 只覆盖公开 API 的 5 个分类（`ai-models`/`ai-products`/`industry`/`paper`/`tip`），不得自行扩展隐藏分类。日报条目与精选条目 SHALL 最终都转换为 `AiHotEntry`，并以 `origin` 区分来源，以复用卡片、详情、收藏逻辑。

#### Scenario: 日报条目与精选条目归一为 AiHotEntry

- **WHEN** 分别映射一个 `/items` 条目与一个 `/daily.sections[].items` 条目
- **THEN** 两者都得到 `AiHotEntry`，精选条目 `origin` 标记为来自 items、日报条目 `origin` 标记为来自 daily，且都可被同一套卡片/收藏逻辑消费

#### Scenario: 分类仅限 5 个公开分类

- **WHEN** 映射条目时遇到 5 个公开分类之一
- **THEN** `category` 映射为对应 `AiHotCategory` 枚举值；遇到空或未知 slug 时 `category` 为 `null`

### Requirement: entryKey 稳定派生

`repository` SHALL 为每个条目派生稳定的 `entryKey`：`/items` 条目（有远端 `id`）使用 `item:<id>`；`/daily.sections[].items` 条目（无远端 id）使用 `daily:<date>:<sourceUrl 的哈希；缺失时回退 title 的哈希>`。对同一条目重复映射 SHALL 得到完全相同的 `entryKey`，以保证去重与收藏不重复。

#### Scenario: items 条目使用远端 id

- **WHEN** 映射一个 `id=abc123` 的 `/items` 条目
- **THEN** 其 `entryKey` 为 `item:abc123`

#### Scenario: 日报条目派生稳定哈希 key

- **WHEN** 对同一日报条目（相同 `date`、相同 `sourceUrl`）映射两次
- **THEN** 两次得到相同的 `entryKey`（形如 `daily:<date>:<hash>`），不随次数变化

#### Scenario: 日报条目缺 sourceUrl 时回退 title

- **WHEN** 映射一个 `sourceUrl` 缺失的日报条目
- **THEN** `entryKey` 基于 `title` 的哈希派生，且对相同 `date`+`title` 稳定

### Requirement: mapper 时间与分类解析容错

DTO → 领域模型的 mapper SHALL 把 ISO 时间字符串解析为领域时间（`Instant`）；当字段缺失或格式非法时 SHALL 返回 `null` 而非抛出异常，保证一条脏数据不会击穿整页解析。

#### Scenario: 合法时间解析成功

- **WHEN** 映射一个 `publishedAt` 为合法 ISO-8601 字符串的条目
- **THEN** `publishedAt` 被解析为对应的领域时间值

#### Scenario: 非法或缺失时间返回 null

- **WHEN** 映射一个 `publishedAt` 缺失或为非法字符串的条目
- **THEN** 该条目 `publishedAt` 为 `null`，映射不抛异常、其余字段照常返回

### Requirement: DailyRepository 日报 404 昨日回落

`DailyRepository` SHALL 编排日报获取：优先返回最新日报；当 `/daily` 返回 404（`NotFound`，当期未生成）时 SHALL 回落到昨日日报（优先本地缓存，必要时请求昨日日期），并 SHALL 在结果中明确标记这是「昨日回落」态，供上层提示用户。成功获取的日报 SHALL 写入 Room 缓存。

#### Scenario: 最新日报存在时直接返回当日

- **WHEN** `/daily` 返回 200
- **THEN** 返回当日日报（标记为非回落态），并写入本地缓存

#### Scenario: 当期未生成时回落昨日并标记

- **WHEN** `/daily` 返回 404（当期未生成）
- **THEN** 返回昨日日报数据（来自缓存或昨日请求），且结果标记为「昨日回落」态

#### Scenario: 当日与昨日均不可得时给出明确态

- **WHEN** `/daily` 404 且昨日日报既无缓存、请求也失败
- **THEN** 返回明确的空/错误态（而非崩溃或返回伪造日报）

### Requirement: SelectedRepository 缓存优先与 ETag/304 复用

`SelectedRepository` SHALL 以「缓存优先」编排精选数据：发起 `/items` 请求时带上该 `queryKey` 已存的 ETag；当网络层返回 304（`NotModified`）时 SHALL 复用本地缓存、不覆盖且不重复写入；返回 200 时 SHALL 用新数据更新该 `queryKey` 的缓存并更新其 `etag`/`nextCursor`。

#### Scenario: 304 时复用本地缓存

- **WHEN** 以某 `queryKey` 已有缓存与 ETag，再次请求且服务端返回 304
- **THEN** 不改写该 `queryKey` 的缓存条目，读取仍返回原缓存内容

#### Scenario: 200 时更新缓存与元数据

- **WHEN** 请求某 `queryKey` 返回 200 与新 ETag
- **THEN** 该 `queryKey` 的缓存被更新，`CacheMetaEntity` 的 `etag` 与 `nextCursor` 同步更新

### Requirement: FavoriteRepository 去重与离线可读

`FavoriteRepository` SHALL 支持按 `AiHotEntry` 收藏与取消收藏：同一 `entryKey`（或同一 url）SHALL NOT 重复收藏；收藏数据 SHALL 离线可读。

#### Scenario: 重复收藏不产生重复项

- **WHEN** 对同一 `AiHotEntry` 连续收藏两次
- **THEN** 收藏列表中该条目仅出现一次

#### Scenario: 取消收藏后状态同步

- **WHEN** 收藏后再取消收藏某 `entryKey`
- **THEN** 该条目从收藏列表移除，收藏状态查询返回未收藏

### Requirement: 清除缓存保护收藏与设置

`repository` SHALL 暴露清除缓存编排：调用后删除日报与精选缓存及缓存元数据，但 SHALL 保留 `FavoriteEntity` 与全部 DataStore 偏好（订阅词、搜索历史、外观、字体、通知设置）。

#### Scenario: 清缓存后收藏与设置仍可读

- **WHEN** 在已有收藏与已写入偏好的情况下调用清除缓存
- **THEN** 收藏列表与偏好读取结果均与清缓存前一致，仅日报/精选缓存被清空

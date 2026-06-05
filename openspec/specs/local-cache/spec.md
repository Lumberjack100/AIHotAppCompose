# Spec: local-cache

## Purpose

本地缓存层，基于 Room 提供日报、精选、收藏与缓存元数据的持久化存储，供 Repository 层读写。

---

## Requirements

### Requirement: Room 数据库与实体定义

`local-cache` SHALL 提供一个 Room `AiHotDatabase`，包含日报（`DailyEntity`/`DailySectionEntity`/`DailyEntryEntity`）、精选（`FeedItemEntity`）、收藏（`FavoriteEntity`）、缓存元数据（`CacheMetaEntity`）实体及其 DAO。所有数据库代码生成 SHALL 使用 KSP（不得使用 KAPT）。网络层 DTO、Room Entity、UI 领域模型 SHALL 保持分开定义，Entity 不得直接复用 DTO 类型。

#### Scenario: 数据库可构建并暴露各 DAO

- **WHEN** 构建 `AiHotDatabase`（in-memory 或文件）
- **THEN** 可获取日报、精选、收藏、缓存元数据对应的 DAO，且各实体表结构成功创建

### Requirement: 日报缓存写入与读取

`local-cache` SHALL 支持把一期日报（报头 `DailyEntity` + 各分节 `DailySectionEntity` + 分节条目 `DailyEntryEntity`）按日期写入，并能按日期完整读回。读回时分节 SHALL 按原始顺序（`sectionIndex`）排列，确保 5 个版块顺序稳定。

#### Scenario: 写入日报后按日期读回且分节保序

- **WHEN** 写入某日期的日报（含多个分节与条目），随后按该日期查询
- **THEN** 返回该日报的报头、全部分节与条目，且分节按写入时的 `sectionIndex` 顺序排列

#### Scenario: 重新写入同一日期覆盖旧数据

- **WHEN** 对同一日期再次写入日报
- **THEN** 该日期下不残留上一次写入的过期分节或条目（按日期整体替换）

### Requirement: 精选缓存按 queryKey 分桶并保序

`FeedItemEntity` SHALL 以 `queryKey`（由 `mode + category + q + since + take` 组合派生）作为分桶维度缓存精选条目，并以 `sortIndex` 保留服务端返回顺序。不同 `queryKey` 的缓存 SHALL 相互独立、互不污染。

#### Scenario: 同一 queryKey 按 sortIndex 顺序读回

- **WHEN** 以某 `queryKey` 写入一页精选条目后按该 `queryKey` 查询
- **THEN** 条目按 `sortIndex` 升序返回，顺序与写入一致

#### Scenario: 不同 queryKey 缓存互不干扰

- **WHEN** 分别以 `queryKey=A` 与 `queryKey=B` 写入条目，再查询 `queryKey=A`
- **THEN** 仅返回 `A` 桶的条目，不混入 `B` 桶的条目

### Requirement: 缓存元数据持久化 ETag 与游标

`CacheMetaEntity` SHALL 按 `queryKey` 持久化该查询的 `etag` 与 `nextCursor`，供网络层在下次请求时带 `If-None-Match` 做 304 条件请求、并据 `nextCursor` 续翻页。

#### Scenario: 按 queryKey 存取 ETag 与 nextCursor

- **WHEN** 以某 `queryKey` 写入 `etag` 与 `nextCursor` 后再读取该 `queryKey`
- **THEN** 返回此前写入的 `etag` 与 `nextCursor`

### Requirement: 收藏持久化与去重

`FavoriteEntity` SHALL 以 `entryKey` 作为唯一键持久化收藏，保留标题、摘要、来源、url 等离线展示所需字段。对同一 `entryKey` 的重复写入 SHALL 不产生重复行。

#### Scenario: 收藏写入后可读且离线可用

- **WHEN** 写入一条收藏后查询收藏列表
- **THEN** 返回该收藏，且其标题、摘要、来源、url 字段完整（无需联网即可展示）

#### Scenario: 同一 entryKey 不重复收藏

- **WHEN** 对同一 `entryKey` 连续写入两次收藏
- **THEN** 收藏表中该 `entryKey` 仅存在一行

### Requirement: 清除缓存的删除边界

`local-cache` SHALL 提供清除缓存能力，删除日报缓存（`DailyEntity`/`DailySectionEntity`/`DailyEntryEntity`）、精选缓存（`FeedItemEntity`）与缓存元数据（`CacheMetaEntity`）。清除缓存 SHALL NOT 删除 `FavoriteEntity`。

#### Scenario: 清缓存只清缓存表

- **WHEN** 在已有日报缓存、精选缓存、缓存元数据与收藏的情况下执行清除缓存
- **THEN** 日报、精选、缓存元数据三类表被清空，而收藏（`FavoriteEntity`）行数不变
